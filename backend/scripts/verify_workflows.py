"""Check the main API workflows using two disposable local MySQL databases."""

import argparse
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager
import http.cookiejar
import json
import os
from pathlib import Path
import socket
import subprocess
import time
from urllib.error import HTTPError, URLError
from urllib.parse import urlencode
from urllib.request import HTTPCookieProcessor, Request, build_opener, urlopen
from uuid import uuid4


BACKEND = Path(__file__).resolve().parents[1]
ADMIN = "verifyadmin"
WAIT_LIMIT_SECONDS = 60
LEGACY_SCHEMA = "e6e02d9:backend/src/main/resources/schema.sql"


class Api:
    def __init__(self, base, username, password):
        self.base = base
        self.opener = build_opener(HTTPCookieProcessor(http.cookiejar.CookieJar()))
        self.call("/auth/login", "POST", {"username": username, "password": password})

    def call(self, path, method="GET", body=None, multipart=False, expected=200):
        status, value = self.request(path, method, body, multipart)
        assert status == expected, (method, path, status, value, expected)
        return value

    def request(self, path, method, body, multipart=False):
        headers = {}
        data = None
        if method != "GET":
            token = self.call("/auth/csrf")
            headers[token["headerName"]] = token["token"]
        if body is not None:
            data = json.dumps(body, ensure_ascii=False).encode()
            headers["Content-Type"] = "application/json"
            if multipart:
                boundary = uuid4().hex
                headers["Content-Type"] = f"multipart/form-data; boundary={boundary}"
                prefix = (
                    f"--{boundary}\r\n"
                    'Content-Disposition: form-data; name="report"\r\n'
                    "Content-Type: application/json\r\n\r\n"
                )
                data = prefix.encode() + data + f"\r\n--{boundary}--\r\n".encode()
        try:
            response = self.opener.open(
                Request(self.base + "/api" + path, data, headers, method=method), timeout=15
            )
        except HTTPError as error:
            response = error
        with response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else None


class LocalRun:
    def __init__(self, args):
        self.args = args
        self.mysql_user = os.environ.get("CLF_TEST_DB_USER", "root")
        self.mysql_password = os.environ["MYSQL_PWD"]
        self.password = uuid4().hex
        self.args.work.mkdir(parents=True, exist_ok=True)

    def sql(self, statement, database=None):
        command = [
            self.args.mysql, "--protocol=TCP", "--host=127.0.0.1",
            f"--port={self.args.db_port}", f"--user={self.mysql_user}",
            "--default-character-set=utf8mb4", "--batch", "--skip-column-names",
        ]
        if database:
            command.append(database)
        return subprocess.check_output(
            command, input=statement.encode() if isinstance(statement, str) else statement
        ).strip()

    @contextmanager
    def database(self):
        name = "clf_verify_" + uuid4().hex[:12]
        self.sql(f"CREATE DATABASE {name} CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci")
        try:
            yield name
        finally:
            self.sql(f"DROP DATABASE {name}")

    @contextmanager
    def server(self, database):
        with socket.socket() as sock:
            sock.bind(("127.0.0.1", 0))
            port = sock.getsockname()[1]
        env = dict(os.environ)
        env.pop("MYSQL_PWD", None)
        env.update(
            DB_URL=f"jdbc:mysql://127.0.0.1:{self.args.db_port}/{database}"
            "?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false",
            DB_USERNAME=self.mysql_user,
            DB_PASSWORD=self.mysql_password,
            APP_ADMIN_USERNAME=ADMIN,
            APP_ADMIN_PASSWORD=self.password,
            QQ_MAIL_AUTH_CODE="",
            SPRING_PROFILES_ACTIVE="",
        )
        base = f"http://127.0.0.1:{port}"
        run_dir = self.args.work / database
        run_dir.mkdir()
        log = run_dir / "backend.log"
        with log.open("wb") as output:
            process = subprocess.Popen(
                [self.args.java, "-jar", str(self.args.jar), f"--server.port={port}",
                 "--server.address=127.0.0.1", "--app.matching.initial-delay-ms=600000"],
                cwd=run_dir, env=env, stdout=output, stderr=subprocess.STDOUT,
            )
            try:
                deadline = time.monotonic() + WAIT_LIMIT_SECONDS
                while time.monotonic() < deadline and process.poll() is None:
                    try:
                        with urlopen(base + "/api/health", timeout=2) as response:
                            if json.load(response) == {"status": "UP", "database": "UP"}:
                                break
                    except (URLError, TimeoutError):
                        pass
                    time.sleep(0.25)
                else:
                    raise RuntimeError(f"Backend is unavailable. See {log}")
                yield base
            finally:
                if process.poll() is None:
                    process.terminate()
                    try:
                        process.wait(timeout=15)
                    except subprocess.TimeoutExpired:
                        process.kill()
                        process.wait(timeout=15)


def verify_upgrade(run):
    with run.database() as database:
        run.sql(subprocess.check_output(["git", "show", LEGACY_SCHEMA], cwd=BACKEND), database)
        run.sql("""
            INSERT INTO sys_user (username,password_hash,display_name,role,enabled)
            VALUES ('fixture-old','placeholder','Fixture','USER',1);
            INSERT INTO item_report (owner_id,type,title,category_id,location_id,occurred_at,description)
            VALUES (1,'LOST','Legacy',2,101,'2026-05-01 12:00:00','Legacy entry');
            INSERT INTO matching_rule (category_id,threshold_score) VALUES (2,90);
        """, database)
        run.sql((BACKEND / "database/migrations/002_interval_matching.sql").read_bytes(), database)
        with run.server(database) as base:
            admin = Api(base, ADMIN, run.password)
            assert admin.call("/admin/statistics")["pendingReviews"] == 1
            assert run.sql("SELECT occurred_at,occurred_at_start FROM item_report WHERE id=1", database) == (
                b"2026-05-01 12:00:00\tNULL"
            )
            assert run.sql("SELECT priority_threshold FROM matching_rule WHERE category_id=2", database) == b"90"
    print("PASS: legacy migration, data retention and new backend startup", flush=True)


def publish(admin, owner, body):
    report = owner.call("/reports", "POST", body, multipart=True)
    admin.call(f"/admin/reports/{report['id']}/review", "POST", {"status": "PUBLISHED"})
    return report["id"]


def match_notices(client):
    return [n for n in client.call("/notifications?size=100")["items"] if n["type"] == "MATCH"]


def verify_new_database(run, base, database):
    admin = Api(base, ADMIN, run.password)
    for username in ("verifyowner", "verifyfinder", "verifyother"):
        admin.call("/admin/users", "POST", dict(
            username=username, displayName=username, password=run.password, role="USER", enabled=True
        ))
    owner, finder, other = (Api(base, u, run.password) for u in ("verifyowner", "verifyfinder", "verifyother"))
    empty = admin.call("/admin/statistics?days=7")
    assert len(empty["activity"]) == 7 and empty["averageHandoverMinutes"] is None
    assert empty["approvedReports"] == 0 and not empty["completedByCategory"]
    owner.call("/admin/statistics", expected=403)
    owner.call("/admin/archive", expected=403)
    admin.call("/admin/statistics?days=8", expected=400)

    report = dict(
        categoryId=2, locationId=101, title="黑色蓝牙耳机", description="圆形耳机盒印有月亮",
        color="黑色", privateFeature="盒内有细划痕",
    )
    lost = dict(report, type="LOST", occurredAt="2026-05-05T21:00", occurredAtStart="2026-05-05T19:00")
    for bad_start in ("2026-05-05T22:00", "2026-04-25T22:00"):
        owner.call("/reports", "POST", dict(lost, occurredAtStart=bad_start), multipart=True, expected=400)
    lost_id = publish(admin, owner, lost)
    found = dict(report, type="FOUND", occurredAt=lost["occurredAtStart"])
    finder.call("/reports", "POST", dict(found, occurredAtStart=lost["occurredAtStart"]), multipart=True, expected=400)
    first = publish(admin, finder, found)
    second = publish(admin, other, found)
    publish(admin, other, dict(found, occurredAt="2026-05-05T18:59"))
    publish(admin, other, dict(found, occurredAt="2026-06-04T21:01"))
    overlap = finder.call("/reports?type=LOST&end=2026-05-05T19:30")["items"]
    assert [r["id"] for r in overlap] == [lost_id]
    finder.call("/matches/refresh", "POST")
    candidates = owner.call("/matches")["items"]
    assert [r["found"]["id"] for r in candidates] == [first, second]
    assert all(r["level"] == "CANDIDATE" and r["found"]["privateFeature"] is None for r in candidates)
    assert candidates[0]["reason"] == "CLOSE_SCORES" and candidates[0]["score"]["timeReliability"] == 0.75
    assert not match_notices(owner) and not match_notices(finder)
    other.call(f"/reports/{second}/withdraw", "POST")
    for _ in range(2):
        owner.call("/matches/refresh", "POST")
    ranked = owner.call("/matches")["items"]
    assert len(ranked) == 1 and ranked[0]["level"] == "PRIORITY"
    assert len(match_notices(owner)) == len(match_notices(finder)) == 1
    print("PASS: time boundaries, lookalikes, evidence, privacy and notification deduplication", flush=True)

    owner_claim = owner.call("/claims", "POST", dict(foundReportId=first, lostReportId=lost_id, proof="盒内划痕"))
    other_claim = other.call("/claims", "POST", dict(foundReportId=first, proof="重复物品"))
    paths = [f"/claims/{claim['id']}" for claim in (owner_claim, other_claim)]
    other.call(paths[0], expected=404)
    admin.call(f"/admin/archive/{first}", "POST", {"reason": "提前归档"}, expected=409)
    decision = dict(accepted=True, handoverAt="2035-05-06T12:00", handoverLocation="服务台")
    other_session = Api(base, "verifyfinder", run.password)
    with ThreadPoolExecutor(max_workers=2) as pool:
        attempts = [
            pool.submit(client.request, path + "/decision", "POST", decision)
            for client, path in zip((finder, other_session), paths, strict=True)
        ]
        statuses = [attempt.result()[0] for attempt in attempts]
    assert sorted(statuses) == [200, 409], statuses
    winner = statuses.index(200)
    loser = 1 - winner
    claimants = (owner, other)
    assert claimants[loser].call(paths[loser])["status"] == "CANCELLED"
    claimants[winner].call(paths[winner] + "/confirm", "POST")
    finder.call(paths[winner] + "/confirm", "POST")
    assert claimants[winner].call(paths[winner])["status"] == "COMPLETED"

    dispute_report = publish(admin, finder, dict(found, title="争议测试物品"))
    disputed = owner.call("/claims", "POST", dict(foundReportId=dispute_report, proof="认领材料"))
    path = f"/claims/{disputed['id']}"
    finder.call(path + "/decision", "POST", decision)
    owner.call(path + "/dispute", "POST", {"reason": "未确认交接"})
    assert admin.call("/admin/statistics")["openDisputes"] == 1
    resolve = "/admin" + path + "/resolve?completed=false"
    owner.call(resolve, "POST", {"reason": "未交付"}, expected=403)
    admin.call(resolve, "POST", {"reason": "未交付"})
    assert admin.call("/admin/statistics")["openDisputes"] == 0
    assert owner.call(path)["status"] == "CANCELLED"
    assert owner.call(f"/reports/{dispute_report}")["status"] == "PUBLISHED"
    print("PASS: concurrent claims, handover and dispute resolution", flush=True)

    pending = owner.call("/reports", "POST", dict(lost, title="待审核测试物品"), multipart=True)
    stats = admin.call("/admin/statistics?days=7")
    assert stats["pendingReviews"] == stats["completedClaims"] == 1
    assert stats["approvedReports"] == 6 and stats["averageHandoverMinutes"] >= 0
    assert sum(d["approvals"] for d in stats["activity"]) == 6
    assert sum(d["completions"] for d in stats["activity"]) == 1
    assert sum(d["completions"] for d in stats["completedByCategory"]) == 1
    assert admin.call("/admin/archive?size=1")["total"] == (3 if winner == 0 else 2)
    admin.call(f"/admin/reports/{pending['id']}/review", "POST", {"status": "REJECTED", "reason": "示例"})
    owner.call(f"/admin/archive/{first}", "POST", {"reason": "无权限"}, expected=403)
    for report_id, previous, term in (
        (first, "COMPLETED", "黑色"), (second, "WITHDRAWN", "黑色"), (pending["id"], "REJECTED", "待审核")
    ):
        path = f"/admin/archive/{report_id}"
        reason = {"reason": "归档实测"}
        admin.call(path, "POST", {"reason": "  "}, expected=400)
        admin.call(path, "POST", reason)
        admin.call(path, "POST", reason, expected=409)
        query = urlencode(dict(archived="true", query=term))
        result = admin.call(f"/admin/archive?{query}")["items"]
        archived = next(r for r in result if r["id"] == report_id)
        assert archived["previousStatus"] == previous and archived["archiveReason"] == reason["reason"]
        assert owner.call("/reports/summary")["completedCount"] == 1
        assert admin.call("/admin/statistics")["completedClaims"] == 1
        admin.call(path + "/restore", "POST", {"reason": "恢复实测"})
        admin.call(path + "/restore", "POST", reason, expected=409)
        assert any(r["id"] == report_id and r["status"] == previous for r in admin.call("/admin/archive")["items"])

    completed_id = int((owner_claim, other_claim)[winner]["id"])
    run.sql(f"""
        UPDATE claim_status_log
        SET created_at = TIMESTAMP(CURRENT_DATE - INTERVAL 10 DAY,
            IF(action='ACCEPT', '11:30:00', '12:00:00'))
        WHERE claim_id={completed_id} AND action IN ('ACCEPT','COMPLETE');
        UPDATE report_status_log
        SET created_at = TIMESTAMP(CURRENT_DATE - INTERVAL 31 DAY, '12:00:00')
        WHERE report_id={int(first)} AND previous_status='PENDING' AND next_status='PUBLISHED';
    """, database)
    week, month, quarter = (admin.call(f"/admin/statistics?days={days}") for days in (7, 30, 90))
    assert [len(period["activity"]) for period in (week, month, quarter)] == [7, 30, 90]
    assert [period["approvedReports"] for period in (week, month, quarter)] == [5, 5, 6]
    assert [period["completedClaims"] for period in (week, month, quarter)] == [0, 1, 1]
    assert week["averageHandoverMinutes"] is None and month["averageHandoverMinutes"] == 30
    print("PASS: statistics, role restrictions, archive and exact restoration", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mysql", default="mysql", help="MySQL client executable")
    parser.add_argument("--java", default="java", help="Java 17 executable")
    parser.add_argument("--db-port", default=3306, type=int)
    parser.add_argument("--jar", required=True, type=lambda path: Path(path).resolve())
    parser.add_argument("--work", required=True, type=lambda path: Path(path).resolve())
    args = parser.parse_args()
    if "MYSQL_PWD" not in os.environ:
        parser.error("Set MYSQL_PWD and optionally CLF_TEST_DB_USER before running.")
    if not args.jar.is_file():
        parser.error("Backend JAR does not exist.")
    runner = LocalRun(args)
    verify_upgrade(runner)
    with runner.database() as database, runner.server(database) as base:
        verify_new_database(runner, base, database)


if __name__ == "__main__":
    main()
