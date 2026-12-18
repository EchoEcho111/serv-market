<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps<{
  stage: number // 0: blank, 1: sweep-in, 2: cobalt-wave, 3: settled interactive
  focusField: 'none' | 'username' | 'password'
}>()

const canvasRef = ref<HTMLCanvasElement | null>(null)

interface Dot {
  gx: number
  gy: number
  nx: number
  ny: number
  u: number // parametric flow order [0..1]
  layer: 'hub' | 'blade' | 'volute' | 'nozzle'
  baseR: number
  dx: number
  dy: number
  vx: number
  vy: number
  revealStart: number
}

interface Ripple {
  x: number
  y: number
  start: number
}

// Logical coordinate canvas: 260 x 236 (padded for spring displacement & ripples)
const LOGICAL_W = 260
const LOGICAL_H = 236
const CX = 118
const CY = 128

const dots: Dot[] = []
const ripples: Ripple[] = []

let rafId = 0
let startTime = 0
let sweepStart = 0
let waveStart = 0
let nextAmbientWave = 0
let pointerX = -9999
let pointerY = -9999
let pointerActive = false
let sealProgress = 0
let gazeProgress = 0
let reducedMotion = false

// Generate original CQPB centrifugal pump volute + 6-blade curved impeller + discharge flange dot matrix
function buildPumpDotMatrix() {
  dots.length = 0
  const spacing = 5.4
  const seen = new Set<string>()

  const pushDot = (
    x: number,
    y: number,
    u: number,
    layer: Dot['layer'],
    baseR = 1.85
  ) => {
    const qx = Math.round(x / spacing) * spacing
    const qy = Math.round(y / spacing) * spacing
    const key = `${Math.round(qx * 10)},${Math.round(qy * 10)}`
    if (seen.has(key)) return
    seen.add(key)

    const rx = qx - CX
    const ry = qy - CY
    const dist = Math.hypot(rx, ry) || 1
    dots.push({
      gx: qx,
      gy: qy,
      nx: rx / dist,
      ny: ry / dist,
      u: Math.max(0, Math.min(1, u)),
      layer,
      baseR,
      dx: 0,
      dy: 0,
      vx: 0,
      vy: 0,
      revealStart: 0
    })
  }

  // 1. Central shaft hub (u: 0.00 -> 0.14)
  for (let r = 0; r <= 12; r += spacing) {
    const count = r === 0 ? 1 : Math.max(6, Math.round((2 * Math.PI * r) / spacing))
    for (let i = 0; i < count; i++) {
      const a = (i / count) * Math.PI * 2
      pushDot(CX + Math.cos(a) * r, CY + Math.sin(a) * r, (r / 14) * 0.14, 'hub', 1.95)
    }
  }

  // 2. Six backward-curved hydraulic impeller blades (u: 0.14 -> 0.44)
  const bladeCount = 6
  for (let b = 0; b < bladeCount; b++) {
    const baseAngle = (b / bladeCount) * Math.PI * 2 - Math.PI / 6
    const steps = 11
    for (let s = 1; s <= steps; s++) {
      const frac = s / steps
      const rad = 16 + frac * 34
      // Backward logarithmic hydraulic curvature
      const theta = baseAngle + frac * 0.88
      const px = CX + Math.cos(theta) * rad
      const py = CY + Math.sin(theta) * rad
      const uVal = 0.14 + frac * 0.28 + (b / bladeCount) * 0.04
      pushDot(px, py, uVal, 'blade', 1.72)
    }
  }

  // 3. Outer spiral volute casing (Archimedean pressure spiral, double-thick precision ring, u: 0.40 -> 0.86)
  // Angle starts at cutwater near top-right (-0.42 rad) and spirals clockwise to discharge neck
  const spiralSteps = 128
  for (let i = 0; i <= spiralSteps; i++) {
    const t = i / spiralSteps
    const angle = -0.35 + t * Math.PI * 1.88
    const baseRadius = 56 + t * 23 // spirals from 56px to 79px
    for (const dr of [-3.2, 2.4]) {
      const r = baseRadius + dr
      const px = CX + Math.cos(angle) * r
      const py = CY + Math.sin(angle) * r
      pushDot(px, py, 0.40 + t * 0.46, 'volute', dr > 0 ? 2.0 : 1.75)
    }
  }

  // 4. Tangential high-pressure discharge outlet & flange extending upper-right (u: 0.84 -> 1.00)
  for (let row = 0; row <= 9; row++) {
    const frac = row / 9
    const nx = CX + 44 + frac * 54
    const nyTop = CY - 81
    const nyBot = CY - 55
    pushDot(nx, nyTop, 0.84 + frac * 0.14, 'nozzle', 2.0)
    pushDot(nx, nyTop + 5.4, 0.84 + frac * 0.14, 'nozzle', 1.7)
    pushDot(nx, nyBot, 0.84 + frac * 0.14, 'nozzle', 2.0)
    pushDot(nx, nyBot - 5.4, 0.84 + frac * 0.14, 'nozzle', 1.7)
  }

  // Discharge flange vertical collar at right end
  const flangeX = CX + 100
  for (let fy = CY - 89; fy <= CY - 47; fy += spacing) {
    pushDot(flangeX, fy, 0.98, 'nozzle', 2.15)
    pushDot(flangeX + 5.4, fy, 1.0, 'nozzle', 1.9)
  }
}

function triggerWave(now: number) {
  waveStart = now
  nextAmbientWave = now + 9500 + Math.random() * 4000
}

function syncStage(stageVal: number) {
  const now = performance.now()
  if (stageVal === 1) {
    sweepStart = now
    for (const d of dots) {
      d.revealStart = now + d.u * 520
    }
  } else if (stageVal === 2) {
    triggerWave(now)
  } else if (stageVal >= 3 && waveStart === 0) {
    nextAmbientWave = now + 7000
  }
}

watch(
  () => props.stage,
  (val) => syncStage(val)
)

function handlePointerMove(e: PointerEvent) {
  const canvas = canvasRef.value
  if (!canvas) return
  const rect = canvas.getBoundingClientRect()
  pointerX = ((e.clientX - rect.left) / rect.width) * LOGICAL_W
  pointerY = ((e.clientY - rect.top) / rect.height) * LOGICAL_H
  pointerActive = true
}

function handlePointerLeave() {
  pointerActive = false
  pointerX = -9999
  pointerY = -9999
}

function handlePointerDown(e: PointerEvent) {
  const canvas = canvasRef.value
  if (!canvas) return
  const rect = canvas.getBoundingClientRect()
  const x = ((e.clientX - rect.left) / rect.width) * LOGICAL_W
  const y = ((e.clientY - rect.top) / rect.height) * LOGICAL_H
  const now = performance.now()
  ripples.push({ x, y, start: now })
  triggerWave(now)
}

function render(now: number) {
  const canvas = canvasRef.value
  if (!canvas) return
  const ctx = canvas.getContext('2d')
  if (!ctx) return

  const dpr = Math.min(window.devicePixelRatio || 1, 2)
  const targetW = Math.round(LOGICAL_W * dpr)
  const targetH = Math.round(LOGICAL_H * dpr)
  if (canvas.width !== targetW || canvas.height !== targetH) {
    canvas.width = targetW
    canvas.height = targetH
  }

  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  ctx.clearRect(0, 0, LOGICAL_W, LOGICAL_H)

  const dt = Math.min(0.032, (now - (startTime || now)) / 1000) || 0.016
  startTime = now

  // Smooth input-aware focus states (password seal + username gaze right)
  const targetSeal = props.focusField === 'password' ? 1 : 0
  const targetGaze = props.focusField === 'username' ? 1 : 0
  sealProgress += (targetSeal - sealProgress) * Math.min(1, dt * 8)
  gazeProgress += (targetGaze - gazeProgress) * Math.min(1, dt * 7)

  // Periodic ambient hydraulic flow pulse once settled
  if (props.stage >= 3 && !reducedMotion && nextAmbientWave > 0 && now >= nextAmbientWave) {
    triggerWave(now)
  }

  // Wave parameter [0..1] sweeps across u over 880ms
  const waveAge = waveStart > 0 ? (now - waveStart) / 880 : -1
  const waveActive = waveAge >= 0 && waveAge <= 1.25
  const wavePos = waveAge * 1.15 - 0.08

  // Expire finished click ripples
  for (let i = ripples.length - 1; i >= 0; i--) {
    if (now - ripples[i].start > 750) ripples.splice(i, 1)
  }

  const timeSec = now / 1000

  // Ink RGB (deep industrial slate) -> Accent RGB (hydraulic cobalt)
  const inkR = 26, inkG = 31, inkB = 46
  const accR = 14, accG = 98, accB = 224

  for (let i = 0; i < dots.length; i++) {
    const d = dots[i]

    // 1. Reveal progress
    let reveal = 1
    if (!reducedMotion) {
      if (props.stage === 0) {
        reveal = 0
      } else if (props.stage === 1 || (sweepStart > 0 && now - d.revealStart < 560)) {
        const raw = (now - d.revealStart) / 520
        if (raw <= 0) {
          reveal = 0
        } else if (raw >= 1) {
          reveal = 1
        } else {
          // Quartic ease-out: 1 - (1 - r)^4
          const inv = 1 - raw
          reveal = 1 - inv * inv * inv * inv
        }
      }
    }

    if (reveal <= 0.005) continue

    // 2. Base idle hydraulic breath + focus posture
    let targetX = 0
    let targetY = (1 - reveal) * 7 // drops smoothly into place during sweep-in

    if (!reducedMotion && props.stage >= 3) {
      const breath = Math.sin(timeSec * 1.45 + d.u * Math.PI * 3.2) * 0.65
      targetX += d.nx * breath
      targetY += d.ny * breath
    }

    // Username focus: subtle lean right toward form
    if (gazeProgress > 0.005) {
      targetX += gazeProgress * (d.layer === 'nozzle' ? 3.2 : 1.8)
    }

    // Password focus: radial seal tightening inward on blades & hub
    if (sealProgress > 0.005) {
      const pull = d.layer === 'blade' || d.layer === 'hub' ? -3.4 : -1.2
      targetX += d.nx * pull * sealProgress
      targetY += d.ny * pull * sealProgress
    }

    // 3. Hydraulic cobalt wave glow & subtle radial swell
    let waveEnergy = 0
    if (waveActive && !reducedMotion) {
      const distU = Math.abs(d.u - wavePos)
      if (distU < 0.16) {
        waveEnergy = Math.cos((distU / 0.16) * (Math.PI / 2))
        targetX += d.nx * waveEnergy * 2.8
        targetY += d.ny * waveEnergy * 2.8
      }
    }

    // 4. Spring-physics cursor repulsion (k = 145, damping = 16.5)
    if (pointerActive && !reducedMotion) {
      const curX = d.gx + d.dx
      const curY = d.gy + d.dy
      const rx = curX - pointerX
      const ry = curY - pointerY
      const dist = Math.hypot(rx, ry)
      if (dist > 0.1 && dist < 44) {
        const push = Math.pow(1 - dist / 44, 2) * 14
        targetX += (rx / dist) * push
        targetY += (ry / dist) * push
      }
    }

    // 5. Click ripples
    for (let rIdx = 0; rIdx < ripples.length; rIdx++) {
      const rp = ripples[rIdx]
      const age = (now - rp.start) / 750
      const radius = age * 145
      const rx = d.gx - rp.x
      const ry = d.gy - rp.y
      const dist = Math.hypot(rx, ry) || 1
      const band = Math.abs(dist - radius)
      if (band < 20) {
        const force = (1 - band / 20) * (1 - age) * 7.5
        targetX += (rx / dist) * force
        targetY += (ry / dist) * force
        waveEnergy = Math.max(waveEnergy, (1 - band / 20) * (1 - age) * 0.85)
      }
    }

    // Spring integration
    const k = 145
    const damp = 16.5
    const ax = (targetX - d.dx) * k - d.vx * damp
    const ay = (targetY - d.dy) * k - d.vy * damp
    d.vx += ax * dt
    d.vy += ay * dt
    d.dx += d.vx * dt
    d.dy += d.vy * dt

    // Color blend between slate ink and hydraulic cobalt
    const tint = Math.min(1, waveEnergy + (d.layer === 'blade' ? 0.18 : 0) + sealProgress * 0.25)
    const cr = Math.round(inkR + (accR - inkR) * tint)
    const cg = Math.round(inkG + (accG - inkG) * tint)
    const cb = Math.round(inkB + (accB - inkB) * tint)

    const radius = d.baseR * (0.28 + 0.72 * reveal) * (1 + waveEnergy * 0.26)
    const alpha = Math.min(1, reveal * (0.86 + waveEnergy * 0.14))

    ctx.fillStyle = `rgba(${cr}, ${cg}, ${cb}, ${alpha.toFixed(3)})`
    ctx.beginPath()
    ctx.arc(d.gx + d.dx, d.gy + d.dy, radius, 0, Math.PI * 2)
    ctx.fill()
  }

  rafId = requestAnimationFrame(render)
}

onMounted(() => {
  reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  buildPumpDotMatrix()
  if (props.stage > 0) {
    syncStage(props.stage)
  }
  rafId = requestAnimationFrame(render)
})

onBeforeUnmount(() => {
  cancelAnimationFrame(rafId)
})
</script>

<template>
  <canvas
    ref="canvasRef"
    class="pump-emblem-canvas"
    role="img"
    aria-label="重庆水泵厂离心泵水力蜗壳与叶轮动态点阵徽标"
    @pointermove="handlePointerMove"
    @pointerleave="handlePointerLeave"
    @pointerdown="handlePointerDown"
  />
</template>

<style scoped>
.pump-emblem-canvas {
  width: 260px;
  height: 236px;
  display: block;
  cursor: pointer;
  touch-action: manipulation;
  user-select: none;
}

@media (max-width: 760px) {
  .pump-emblem-canvas {
    width: 204px;
    height: 185px;
  }
}
</style>
