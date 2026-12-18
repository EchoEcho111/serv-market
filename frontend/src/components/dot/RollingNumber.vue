<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    value: number
    decimals?: number
    duration?: number
    prefix?: string
    suffix?: string
  }>(),
  {
    decimals: 0,
    duration: 420,
    prefix: '',
    suffix: ''
  }
)

const displayVal = ref(0)
let rafId: number | null = null

function cancelAnim() {
  if (rafId !== null) {
    window.cancelAnimationFrame(rafId)
    rafId = null
  }
}

function animateTo(target: number) {
  cancelAnim()
  const safeTarget = Number.isFinite(target) ? target : 0
  const reduceMotion =
    typeof window !== 'undefined' &&
    window.matchMedia?.('(prefers-reduced-motion: reduce)').matches

  if (reduceMotion || props.duration <= 0) {
    displayVal.value = safeTarget
    return
  }

  const startVal = displayVal.value
  const delta = safeTarget - startVal
  if (Math.abs(delta) < 1e-4) {
    displayVal.value = safeTarget
    return
  }

  const startTime = performance.now()
  const dur = props.duration

  const tick = (now: number) => {
    const elapsed = now - startTime
    const t = Math.min(1, elapsed / dur)
    // Strong exponential ease-out matching Apple / Emil curves
    const eased = t === 1 ? 1 : 1 - Math.pow(2, -10 * t)
    displayVal.value = startVal + delta * eased
    if (t < 1) {
      rafId = window.requestAnimationFrame(tick)
    } else {
      displayVal.value = safeTarget
      rafId = null
    }
  }

  rafId = window.requestAnimationFrame(tick)
}

const formatted = computed(() => {
  const n = Number.isFinite(displayVal.value) ? displayVal.value : 0
  return `${props.prefix}${n.toFixed(props.decimals)}${props.suffix}`
})

onMounted(() => {
  animateTo(props.value)
})

watch(
  () => props.value,
  (next) => {
    animateTo(next)
  }
)

onBeforeUnmount(() => {
  cancelAnim()
})
</script>

<template>
  <span class="rolling-num">{{ formatted }}</span>
</template>

<style scoped>
.rolling-num {
  font-variant-numeric: tabular-nums;
}
</style>
