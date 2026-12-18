<script setup lang="ts">
import { computed, ref } from 'vue'

export interface DotMatrixPoint {
  label: string
  value: number
  hint?: string
  highlight?: boolean
}

const props = withDefaults(
  defineProps<{
    points: DotMatrixPoint[]
    rows?: number
    unit?: string
  }>(),
  {
    rows: 6,
    unit: ''
  }
)

const hoveredIndex = ref<number | null>(null)

const maxVal = computed(() => {
  const m = Math.max(...props.points.map((p) => Number(p.value) || 0), 0)
  return m > 0 ? m : 1
})

const columns = computed(() => {
  return props.points.map((pt, idx) => {
    const val = Math.max(0, Number(pt.value) || 0)
    // Reserve at least 1 lit dot for any non-zero value
    const lit = val <= 0 ? 0 : Math.max(1, Math.min(props.rows, Math.round((val / maxVal.value) * props.rows)))
    const isLatest = pt.highlight ?? idx === props.points.length - 1
    return {
      ...pt,
      idx,
      val,
      lit,
      isLatest
    }
  })
})

const activePoint = computed(() => {
  if (hoveredIndex.value === null) return null
  return columns.value[hoveredIndex.value] || null
})

const axisLabels = computed(() => {
  const n = columns.value.length
  if (n === 0) return { start: '', mid: '', end: '' }
  if (n === 1) return { start: columns.value[0].label, mid: '', end: '' }
  const midIdx = Math.floor((n - 1) / 2)
  return {
    start: columns.value[0].label,
    mid: n >= 5 ? columns.value[midIdx].label : '',
    end: columns.value[n - 1].label
  }
})
</script>

<template>
  <div class="dm-chart" @mouseleave="hoveredIndex = null">
    <div class="dm-hover-bar" aria-live="polite">
      <template v-if="activePoint">
        <span class="dm-hb-label">{{ activePoint.label }}</span>
        <span class="dm-hb-val num">{{ activePoint.hint || `${activePoint.val.toFixed(1)}${unit}` }}</span>
      </template>
      <span v-else class="dm-hb-idle">悬停点阵柱查看各期明细</span>
    </div>

    <div
      class="dm-grid"
      :class="{ spacious: columns.length <= 12 }"
      :style="{ gridTemplateColumns: `repeat(${Math.max(columns.length, 1)}, minmax(0, 1fr))` }"
      role="img"
      aria-label="点阵趋势分布图"
    >
      <div
        v-for="col in columns"
        :key="col.idx"
        class="dm-col"
        :class="{ hovered: hoveredIndex === col.idx, current: col.isLatest }"
        @mouseenter="hoveredIndex = col.idx"
      >
        <span
          v-for="r in rows"
          :key="r"
          class="dm-dot"
          :class="{
            lit: rows - r < col.lit,
            accent: col.isLatest && rows - r < col.lit
          }"
          :style="{
            transitionDelay: `${Math.min(col.idx * 16 + (rows - r) * 14, 240)}ms`
          }"
        ></span>
      </div>
    </div>

    <div v-if="columns.length <= 12" class="dm-axis-all" :style="{ gridTemplateColumns: `repeat(${Math.max(columns.length, 1)}, minmax(0, 1fr))` }">
      <span
        v-for="col in columns"
        :key="col.idx"
        class="dm-axis-cell"
        :class="{ active: col.isLatest || hoveredIndex === col.idx }"
      >
        {{ col.label }}
      </span>
    </div>
    <div v-else class="dm-axis">
      <span>{{ axisLabels.start }}</span>
      <span>{{ axisLabels.mid }}</span>
      <span class="dm-axis-end">{{ axisLabels.end }}</span>
    </div>
  </div>
</template>

<style scoped>
.dm-chart {
  display: flex;
  flex-direction: column;
  gap: 8px;
  width: 100%;
}

.dm-hover-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 18px;
  font-size: 11px;
  color: var(--ink-muted);
}

.dm-hb-label {
  color: var(--ink-secondary);
  font-weight: 500;
}

.dm-hb-val {
  color: var(--accent-hydraulic);
  font-weight: 600;
}

.dm-hb-idle {
  opacity: 0.72;
}

.dm-grid {
  display: grid;
  gap: 4px;
  align-items: end;
  padding: 2px 0;
}

.dm-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4.5px;
  width: 100%;
  max-width: 28px;
  justify-self: center;
  padding: 6px 0;
  border-radius: 10px;
  cursor: default;
  transition: background-color 180ms var(--ease-apple);
}

.dm-col.current {
  background: var(--accent-hydraulic-soft);
}

.dm-col.hovered {
  background: var(--surface-subtle);
}

.dm-col.current.hovered {
  background: oklch(92% 0.04 256);
}

.dm-dot {
  width: 5.5px;
  height: 5.5px;
  border-radius: 999px;
  background: var(--dot-inactive);
  transition: background-color 200ms var(--ease-apple),
    transform 160ms var(--ease-apple);
}

.dm-grid.spacious .dm-dot {
  width: 7px;
  height: 7px;
}

.dm-grid.spacious .dm-col {
  gap: 5.5px;
}

.dm-dot.lit {
  background: oklch(64% 0.015 258);
}

.dm-col.hovered .dm-dot.lit {
  background: var(--ink-primary);
  transform: scale(1.12);
}

.dm-dot.accent {
  background: var(--accent-hydraulic);
}

.dm-col.hovered .dm-dot.accent {
  background: var(--accent-hydraulic-hover);
}

.dm-axis-all {
  display: grid;
  gap: 4px;
  font-size: 11px;
  color: var(--ink-muted);
  font-variant-numeric: tabular-nums;
}

.dm-axis-cell {
  text-align: center;
  transition: color var(--dur-fast) var(--ease-apple);
}

.dm-axis-cell.active {
  color: var(--accent-hydraulic);
  font-weight: 600;
}

.dm-axis {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: var(--ink-muted);
  font-variant-numeric: tabular-nums;
}

.dm-axis-end {
  color: var(--ink-secondary);
  font-weight: 500;
}
</style>
