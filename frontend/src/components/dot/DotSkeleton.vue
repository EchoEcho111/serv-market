<script setup lang="ts">
withDefaults(
  defineProps<{
    rows?: number
    dotsPerRow?: number
  }>(),
  {
    rows: 3,
    dotsPerRow: 16
  }
)
</script>

<template>
  <div class="dot-skeleton" role="status" aria-label="正在加载数据">
    <div v-for="r in rows" :key="r" class="ds-row">
      <span
        v-for="c in dotsPerRow"
        :key="c"
        class="ds-dot"
        :style="{ animationDelay: `${(r - 1) * 90 + (c - 1) * 32}ms` }"
      ></span>
    </div>
  </div>
</template>

<style scoped>
.dot-skeleton {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 20px 4px;
}

.ds-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ds-dot {
  width: 5px;
  height: 5px;
  border-radius: 999px;
  background: var(--dot-inactive);
  animation: dotPulse 1.15s ease-in-out infinite;
}

.ds-row:nth-child(2) .ds-dot:nth-last-child(-n + 3),
.ds-row:nth-child(3) .ds-dot:nth-last-child(-n + 5) {
  opacity: 0;
  animation: none;
}

@keyframes dotPulse {
  0%,
  100% {
    opacity: 0.35;
    transform: scale(0.92);
  }
  50% {
    opacity: 1;
    transform: scale(1.12);
    background: var(--border-strong);
  }
}

@media (prefers-reduced-motion: reduce) {
  .ds-dot {
    animation: none;
    opacity: 0.6;
  }
}
</style>
