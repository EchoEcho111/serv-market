<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    /** Percentage 0..100 */
    percent: number
    /** Number of discrete dots in the bar */
    dotCount?: number
    /** Dot diameter in px */
    dotSize?: number
    /** Left header label */
    label?: string
    /** Right strong value */
    valueText?: string
    /** Right muted sub-text */
    subText?: string
    /** Dot color tone */
    tone?: 'ink' | 'cobalt' | 'emerald' | 'crimson'
  }>(),
  {
    dotCount: 28,
    dotSize: 5.5,
    label: '',
    valueText: '',
    subText: '',
    tone: 'ink'
  }
)

const clamped = computed(() => Math.max(0, Math.min(100, Number(props.percent) || 0)))
const activeCount = computed(() => Math.round((clamped.value / 100) * props.dotCount))
</script>

<template>
  <div class="dot-bar-wrap">
    <div v-if="label || valueText || subText" class="db-meta">
      <span class="db-label">{{ label }}</span>
      <span class="db-right">
        <strong v-if="valueText" class="db-val num">{{ valueText }}</strong>
        <span v-if="subText" class="db-sub">{{ subText }}</span>
      </span>
    </div>
    <div
      class="db-track"
      role="progressbar"
      :aria-valuenow="Math.round(clamped)"
      aria-valuemin="0"
      aria-valuemax="100"
      :aria-label="label || '进度'"
    >
      <span
        v-for="i in dotCount"
        :key="i"
        class="db-dot"
        :class="[`tone-${tone}`, { active: i <= activeCount }]"
        :style="{
          width: `${dotSize}px`,
          height: `${dotSize}px`,
          transitionDelay: `${Math.min((i - 1) * 8, 220)}ms`
        }"
      ></span>
    </div>
  </div>
</template>

<style scoped>
.dot-bar-wrap {
  display: flex;
  flex-direction: column;
  gap: 7px;
  width: 100%;
  min-width: 0;
}

.db-meta {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: var(--space-2);
  font-size: 12px;
}

.db-label {
  color: var(--ink-muted);
  white-space: nowrap;
}

.db-right {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  min-width: 0;
}

.db-val {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-primary);
}

.db-sub {
  font-size: 12px;
  color: var(--ink-muted);
  white-space: nowrap;
}

.db-track {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 3px;
  width: 100%;
}

.db-dot {
  border-radius: 999px;
  background: var(--dot-inactive);
  flex-shrink: 0;
  transition: background-color 220ms var(--ease-apple);
}

.db-dot.active.tone-ink {
  background: var(--ink-primary);
}

.db-dot.active.tone-cobalt {
  background: var(--accent-hydraulic);
}

.db-dot.active.tone-emerald {
  background: var(--signal-emerald);
}

.db-dot.active.tone-crimson {
  background: var(--signal-crimson);
}
</style>
