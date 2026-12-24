<script setup>
import { computed } from 'vue'

const props = defineProps({ activity: { type: Array, required: true } })
const columns = [
  { key: 'approvals', title: '审核通过', className: 'approval-line' },
  { key: 'completions', title: '完成归还', className: 'completion-line' },
]
const top = 14
const bottom = 150
const left = 38
const right = 598
const steps = computed(() =>
  Math.max(
    1,
    Math.ceil(
      Math.max(0, ...props.activity.flatMap((row) => columns.map(({ key }) => row[key]))) / 4,
    ),
  ),
)
const gridLines = computed(() =>
  Array.from({ length: 5 }, (_, index) => ({
    y: bottom - (index * (bottom - top)) / 4,
    value: index * steps.value,
  })),
)
function xAt(index) {
  return left + ((right - left) * index) / Math.max(1, props.activity.length - 1)
}
function points(key) {
  return props.activity
    .map(
      (row, index) => `${xAt(index)},${bottom - ((bottom - top) * row[key]) / (4 * steps.value)}`,
    )
    .join(' ')
}
const dates = computed(() => {
  const last = props.activity.length - 1
  if (last < 1) return []
  return [0, Math.floor(last / 2), last].map((index) => ({
    x: xAt(index),
    date: props.activity[index].date.slice(5),
    anchor: index === 0 ? 'start' : index === last ? 'end' : 'middle',
  }))
})
</script>

<template>
  <div>
    <div class="legend">
      <span v-for="column in columns" :key="column.key">
        <i :class="column.className" aria-hidden="true" />{{ column.title }}
      </span>
    </div>
    <svg
      class="trend-chart"
      viewBox="0 0 618 179"
      role="img"
      aria-label="每日审核通过次数和完成归还次数趋势图"
    >
      <g v-for="line in gridLines" :key="line.value">
        <line :x1="left" :x2="right" :y1="line.y" :y2="line.y" class="grid-line" />
        <text :x="left - 6" :y="line.y + 4" text-anchor="end">{{ line.value }}</text>
      </g>
      <polyline
        v-for="column in columns"
        :key="column.key"
        :points="points(column.key)"
        :class="column.className"
        class="trend-line"
        vector-effect="non-scaling-stroke"
      />
      <text v-for="date in dates" :key="date.date" :x="date.x" y="171" :text-anchor="date.anchor">
        {{ date.date }}
      </text>
    </svg>
    <details class="daily-values">
      <summary>查看每日明细</summary>
      <div class="daily-table">
        <table>
          <thead>
            <tr>
              <th>日期</th>
              <th>审核通过</th>
              <th>完成归还</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in activity" :key="row.date">
              <td>{{ row.date }}</td>
              <td>{{ row.approvals }}</td>
              <td>{{ row.completions }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </details>
  </div>
</template>

<style scoped>
.legend,
.legend span {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.legend {
  gap: 8px 16px;
  color: var(--campus-muted);
  font-size: 13px;
}
.legend i {
  width: 16px;
  border-top: 2px solid var(--line);
}
.approval-line {
  --line: var(--campus-accent);
}
.completion-line {
  --line: #9d621a;
  stroke-dasharray: 5 3;
}
.legend .completion-line {
  border-top-style: dashed;
}
.trend-chart {
  display: block;
  width: 100%;
  margin-top: 10px;
}
.trend-chart text {
  fill: var(--campus-muted);
  font-size: 13px;
}
.trend-line {
  fill: none;
  stroke: var(--line);
  stroke-linejoin: round;
  stroke-width: 2.1;
}
.grid-line {
  stroke: var(--campus-border);
}
.daily-values summary {
  padding: 5px 0;
  color: var(--campus-accent);
  cursor: pointer;
  font-size: 13px;
}
.daily-table {
  max-height: 240px;
  overflow: auto;
}
.daily-table table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
  font-size: 13px;
}
.daily-table td,
.daily-table th {
  padding: 6px 8px;
  border-bottom: 1px solid var(--campus-border);
}
.daily-table th {
  position: sticky;
  top: 0;
  background: var(--campus-soft);
}

@media (max-width: 600px) {
  .trend-chart text {
    font-size: 19px;
  }
}
</style>
