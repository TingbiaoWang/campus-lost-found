"""Create a reproducible synthetic TSV without using account or report data."""

import argparse
import csv
from datetime import datetime, timedelta
from pathlib import Path
from random import Random


SEED = 20261224
HEADER = (
    "split scenario id owner_id type category_id category location_path "
    "time_end time_start color brand title description truth_found_id"
).split()
SCENARIOS = ("precise", "interval", "wide_interval", "lookalike", "missing", "no_match")
CATALOG = (
    ("电子产品", "无线耳机", "耳机盒", ("月亮贴纸", "软壳保护套", "短挂绳")),
    ("衣物", "运动外套", "拉链外套", ("袖口有白线", "胸前有图案", "内侧有口袋")),
    ("证件", "校园卡套", "透明卡套", ("侧边有挂链", "背面有贴纸", "套内有卡片")),
    ("生活用品", "保温水杯", "便携水杯", ("杯盖有提手", "底部有胶垫", "杯身有条纹")),
)
COLORS = ("黑色", "蓝色", "白色", "绿色", "灰色", "红色")
PLACES = ("1/11", "1/12", "2/21", "2/22", "3/31", "3/32")


def timestamp(value):
    return value.isoformat(timespec="minutes") if value is not None else "-"


def scenarios(seed):
    rng = Random(seed)
    next_id = 1
    for split, repetitions, first_day in (
        ("dev", 10, datetime(2026, 4, 1, 9)),
        ("eval", 30, datetime(2026, 7, 1, 9)),
    ):
        order = list(SCENARIOS) * repetitions
        rng.shuffle(order)
        for index, scenario in enumerate(order):
            category_id = rng.randrange(len(CATALOG)) + 1
            category, item, alias, details = CATALOG[category_id - 1]
            color = rng.choice(COLORS)
            place = rng.choice(PLACES)
            detail = rng.choice(details)
            day = first_day + timedelta(days=index // 4, minutes=rng.randrange(0, 480))
            found_at = day + timedelta(minutes=rng.randrange(0, 180))
            start = None
            end = day
            if scenario in ("interval", "wide_interval"):
                end = day + timedelta(hours=rng.choice((2, 3, 4, 5)))
                start = day - timedelta(hours=0 if scenario == "interval" else rng.choice((24, 48, 72)))
            elif scenario == "missing" and rng.random() < 0.5:
                start, end = day - timedelta(hours=1), day + timedelta(hours=4)

            query_id = next_id
            next_id += 1
            has_truth = scenario != "no_match"

            def row(row_id, role, label, row_place, at, earliest, shade, title, description, truth):
                return (
                    split, label, row_id, row_id + 10000, role, category_id, category,
                    row_place, timestamp(at), timestamp(earliest), shade, "-", title, description, truth,
                )

            lost_title = item if scenario == "missing" else color + item
            lost_description = "只记得大致外观" if scenario == "missing" else f"{alias}，{detail}"
            yield row(
                query_id, "LOST", scenario, place, end, start,
                "-" if scenario == "missing" else color, lost_title, lost_description,
                query_id + 1 if has_truth else "-",
            )
            if has_truth:
                found_title = color + (alias if rng.random() < 0.35 else item)
                found_detail = detail if rng.random() < 0.75 else "外观有日常使用痕迹"
                yield row(
                    next_id, "FOUND", "corpus", place if rng.random() < 0.8 else rng.choice(PLACES),
                    found_at, None, color, found_title, f"{alias}，{found_detail}", "-",
                )
                next_id += 1

            distractors = rng.randint(2, 4) if scenario in ("lookalike", "no_match") else rng.randint(0, 2)
            for _ in range(distractors):
                similar = scenario in ("lookalike", "no_match") or rng.random() < 0.45
                other_color = color if similar else rng.choice(COLORS)
                other_place = place if similar else rng.choice(PLACES)
                other_detail = rng.choice([feature for feature in details if feature != detail])
                yield row(
                    next_id, "FOUND", "corpus", other_place, day + timedelta(hours=rng.randint(1, 36)),
                    None, other_color, other_color + item, f"{alias}，{other_detail}", "-",
                )
                next_id += 1


def generate(seed):
    rows = list(scenarios(seed))
    shuffled = list(range(1, len(rows) + 1))
    Random(seed + 1).shuffle(shuffled)
    ids = {row[2]: new_id for row, new_id in zip(rows, shuffled, strict=True)}
    # The scorer breaks ties by report ID. Randomize IDs so correct records
    # do not consistently precede their same-event distractors.
    for row in rows:
        split, label, row_id, _, *fields, truth = row
        new_id = ids[row_id]
        yield split, label, new_id, new_id + 10000, *fields, ids[truth] if truth != "-" else "-"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path)
    parser.add_argument("--seed", type=int, default=SEED)
    args = parser.parse_args()
    with args.output.open("w", encoding="utf-8", newline="") as output:
        writer = csv.writer(output, delimiter="\t", lineterminator="\n")
        writer.writerow(HEADER)
        writer.writerows(generate(args.seed))


if __name__ == "__main__":
    main()
