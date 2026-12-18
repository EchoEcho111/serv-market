<script setup lang="ts">
import { computed } from 'vue'

export interface SegmentedOption {
  value: string
  label: string
  count?: number
  alert?: boolean
}

const props = withDefaults(
  defineProps<{
    modelValue: string
    options: SegmentedOption[]
    size?: 'sm' | 'md'
    ariaLabel?: string
  }>(),
  {
    size: 'md',
    ariaLabel: '视图切换'
  }
)

const emit = defineEmits<{
  (e: 'update:modelValue', v: string): void
}>()

const activeIndex = computed(() => {
  const idx = props.options.findIndex((o) => o.value === props.modelValue)
  return idx >= 0 ? idx : 0
})

const thumbStyle = computed(() => {
  const count = Math.max(props.options.length, 1)
  return {
    width: `calc((100% - 6px) / ${count})`,
    transform: `translate3d(${activeIndex.value * 100}%, 0, 0)`
  }
})
</script>

<template>
  <div
    class="seg-pill"
    :class="`size-${size}`"
    role="tablist"
    :aria-label="ariaLabel"
  >
    <span class="seg-thumb" :style="thumbStyle" aria-hidden="true"></span>
    <button
      v-for="opt in options"
      :key="opt.value"
      type="button"
      role="tab"
      :aria-selected="modelValue === opt.value"
      class="seg-opt"
      :class="{ active: modelValue === opt.value }"
      @click="emit('update:modelValue', opt.value)"
    >
      <span class="seg-lbl">{{ opt.label }}</span>
      <span
        v-if="opt.count !== undefined"
        class="seg-badge num"
        :class="{ alert: opt.alert && opt.count > 0 }"
      >
        {{ opt.count }}
      </span>
    </button>
  </div>
</template>

<style scoped>
.seg-pill {
  position: relative;
  display: inline-grid;
  grid-auto-flow: column;
  grid-auto-columns: 1fr;
  align-items: center;
  padding: 3px;
  border-radius: 11px;
  background: var(--surface-subtle);
  user-select: none;
}

.seg-pill.size-sm {
  border-radius: 9px;
}

.seg-thumb {
  position: absolute;
  top: 3px;
  left: 3px;
  bottom: 3px;
  border-radius: 8px;
  background: var(--surface-elevated);
  box-shadow: 0 1px 3px oklch(19% 0.024 260 / 0.08),
    0 1px 1px oklch(19% 0.024 260 / 0.04);
  transition: transform 200ms var(--ease-apple);
  pointer-events: none;
}

.seg-pill.size-sm .seg-thumb {
  border-radius: 6px;
}

.seg-opt {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  height: 30px;
  padding: 0 12px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: var(--ink-muted);
  font-family: var(--font-sans);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  white-space: nowrap;
  transition: color var(--dur-fast) var(--ease-apple),
    transform var(--dur-press) var(--ease-apple);
}

.seg-pill.size-sm .seg-opt {
  height: 26px;
  padding: 0 10px;
  font-size: 12px;
}

.seg-opt:hover {
  color: var(--ink-primary);
}

.seg-opt:active {
  transform: scale(0.97);
}

.seg-opt.active {
  color: var(--ink-primary);
  font-weight: 600;
}

.seg-badge {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 18px;
  height: 17px;
  padding: 0 5px;
  border-radius: var(--radius-pill);
  background: oklch(91% 0.01 252);
  color: var(--ink-secondary);
  font-size: 11px;
  font-weight: 600;
}

.seg-opt.active .seg-badge {
  background: var(--accent-hydraulic-soft);
  color: var(--accent-hydraulic);
}

.seg-badge.alert {
  background: var(--signal-crimson-soft);
  color: var(--signal-crimson);
}
</style>
