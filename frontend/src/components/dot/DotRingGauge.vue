<script setup lang="ts">
import { computed } from 'vue'
import RollingNumber from './RollingNumber.vue'

const props = withDefaults(
  defineProps<{
    /** Percentage from 0 to 100 */
    percent: number
    /** Total discrete dots around the ring */
    dotCount?: number
    /** Outer box diameter in px */
    size?: number
    /** Top small caption inside the ring */
    topLabel?: string
    /** Main value text inside the ring (static fallback) */
    valueText?: string
    /** Numeric value for rolling animation */
    valueNumber?: number
    /** Decimal places for valueNumber */
    decimals?: number
    /** Optional unit suffix right beside main value */
    unitText?: string
    /** Bottom muted caption inside the ring */
    bottomLabel?: string
    /** Highlight the leading active dot in hydraulic cobalt */
    cobaltTip?: boolean
  }>(),
  {
    dotCount: 40,
    size: 140,
    topLabel: '',
    valueText: '',
    decimals: 1,
    unitText: '',
    bottomLabel: '',
    cobaltTip: true
  }
)

const clamped = computed(() => Math.max(0, Math.min(100, Number(props.percent) || 0)))
const activeCount = computed(() => Math.round((clamped.value / 100) * props.dotCount))

const dots = computed(() => {
  const count = props.dotCount
  const radius = props.size / 2 - 7
  const cx = props.size / 2
  const cy = props.size / 2
  const list = []
  for (let i = 0; i < count; i++) {
    // Start at 12 o'clock (-90deg), clockwise
    const angle = (i / count) * Math.PI * 2 - Math.PI / 2
    const x = cx + Math.cos(angle) * radius
    const y = cy + Math.sin(angle) * radius
    const isActive = i < activeCount.value
    const isTip = props.cobaltTip && activeCount.value > 0 && i === activeCount.value - 1
    list.push({
      index: i,
      x,
      y,
      isActive,
      isTip,
      delay: `${Math.min(i * 10, 320)}ms`
    })
  }
  return list
})
</script>

<template>
  <div
    class="dot-ring"
    :style="{ width: `${size}px`, height: `${size}px` }"
    role="img"
    :aria-label="`${topLabel || '完成率'} ${valueText || clamped.toFixed(1) + '%'}`"
  >
    <svg class="dot-ring-svg" :viewBox="`0 0 ${size} ${size}`" aria-hidden="true">
      <circle
        v-for="d in dots"
        :key="d.index"
        :cx="d.x"
        :cy="d.y"
        :r="d.isTip ? 3.2 : 2.65"
        class="ring-dot"
        :class="{ active: d.isActive, tip: d.isTip }"
        :style="{ transitionDelay: d.delay }"
      />
    </svg>

    <div class="dot-ring-center">
      <span v-if="topLabel" class="dr-top">{{ topLabel }}</span>
      <div class="dr-val-row">
        <span class="dr-val num">
          <RollingNumber
            v-if="valueNumber !== undefined"
            :value="valueNumber"
            :decimals="decimals"
            :duration="460"
          />
          <template v-else>{{ valueText || clamped.toFixed(0) }}</template>
        </span>
        <span v-if="unitText" class="dr-unit">{{ unitText }}</span>
      </div>
      <span v-if="bottomLabel" class="dr-bot">{{ bottomLabel }}</span>
    </div>
  </div>
</template>

<style scoped>
.dot-ring {
  position: relative;
  flex-shrink: 0;
  display: grid;
  place-items: center;
  user-select: none;
}

.dot-ring-svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: visible;
}

.ring-dot {
  fill: var(--dot-inactive);
  transition: fill 260ms var(--ease-apple);
}

.ring-dot.active {
  fill: var(--ink-primary);
}

.ring-dot.tip {
  fill: var(--accent-hydraulic);
}

.dot-ring-center {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  padding: 0 12px;
}

.dr-top {
  font-size: 11px;
  color: var(--ink-muted);
  line-height: 1.2;
}

.dr-val-row {
  display: inline-flex;
  align-items: baseline;
  gap: 2px;
  margin-top: 3px;
}

.dr-val {
  font-size: 26px;
  font-weight: 700;
  line-height: 1.05;
  letter-spacing: -0.03em;
  color: var(--ink-primary);
}

.dr-unit {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-secondary);
}

.dr-bot {
  margin-top: 4px;
  font-size: 11px;
  color: var(--ink-muted);
  line-height: 1.25;
  max-width: 102px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
