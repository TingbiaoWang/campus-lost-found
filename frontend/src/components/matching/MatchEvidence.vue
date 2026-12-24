<script setup>
import { computed } from 'vue'

const props = defineProps({
  match: { type: Object, required: true },
})

const details = [
  ['category', '类别'],
  ['location', '地点'],
  ['time', '时间'],
  ['color', '颜色'],
  ['text', '名称与描述'],
]
const decisions = {
  SUFFICIENT_EVIDENCE: '此线索满足重点提醒条件，仍需核实物品归属。',
  SCORE_BELOW_PRIORITY: '匹配总分未达到主动提醒阈值。',
  LOW_COVERAGE: '参与评分的有效证据不足，暂不主动提醒。',
  LOW_TEXT_SCORE: '名称与描述的相似度未达到主动提醒要求。',
  CLOSE_SCORES: '有其他候选得分接近，建议对比后再申请认领。',
  LOWER_RANK: '还有排位更靠前的线索，此条供对比查看。',
}
const timeExplanation = computed(() => {
  const { lost, found, score } = props.match
  if (!lost.occurredAtStart) return ''
  const inside = found.occurredAt <= lost.occurredAt
  const relation = inside ? '拾获时间落在估计的遗失区间内' : '拾获时间晚于估计的遗失区间'
  const reliability = (Number(score.timeReliability) * 100).toFixed(1)
  return `${relation}，时间项按原权重的 ${reliability}% 计入。`
})
</script>

<template>
  <div>
    <dl class="score-details">
      <div v-for="[key, label] in details" :key="key">
        <dt>{{ label }}</dt>
        <dd>
          {{ match.score[key] == null ? '未参与' : Number(match.score[key]).toFixed(0) + ' 分' }}
        </dd>
      </div>
    </dl>
    <p v-if="timeExplanation" class="evidence-note">{{ timeExplanation }}</p>
    <p class="evidence-note">
      {{ decisions[match.reason] || '查看分项得分，核实线索是否与物品相符。' }}
    </p>
  </div>
</template>

<style scoped>
.score-details {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 20px;
  margin: 14px 0 0;
  font-size: 13px;
  color: #718096;
}
.score-details div {
  display: flex;
  gap: 6px;
}
.score-details dd {
  margin: 0;
  font-weight: 600;
  color: #35435d;
}
.evidence-note {
  margin: 8px 0 0;
  font-size: 13px;
  color: #52617a;
}
</style>
