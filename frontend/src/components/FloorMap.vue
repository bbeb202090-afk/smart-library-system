<template>
  <div class="floor-map">
    <div class="map-stage">
      <svg viewBox="0 0 1000 700" role="img" :aria-label="`${floor?.name || ''}楼层图`">
        <image
          v-if="floor?.mapPath"
          :href="floor.mapPath"
          x="0"
          y="0"
          width="1000"
          height="700"
          preserveAspectRatio="xMidYMid meet"
        />

        <g
          v-for="area in parsedAreas"
          :key="area.id"
          class="area-group"
          :class="{ selected: area.id === selectedId }"
          @click="$emit('select', area)"
        >
          <polygon
            class="area-shape"
            :class="[area.openState.toLowerCase(), { selected: area.id === selectedId }]"
            :points="pointsAttr(area.pts)"
          >
            <title>{{ area.name }} · {{ openStateLabel(area.openState) }}</title>
          </polygon>
          <polygon
            v-if="area.id === selectedId"
            class="area-glow"
            :points="pointsAttr(area.pts)"
          />
          <text
            class="area-label"
            :x="centroid(area.pts).x"
            :y="centroid(area.pts).y"
            text-anchor="middle"
          >
            {{ area.name }}
          </text>
        </g>

        <g v-for="shelf in shelves" :key="`shelf-${shelf.id}`" class="shelf">
          <rect
            :x="shelf.x * 1000 - 16"
            :y="shelf.y * 700 - 7"
            width="32"
            height="14"
            rx="3"
          >
            <title>书架 {{ shelf.code }}</title>
          </rect>
          <text
            :x="shelf.x * 1000"
            :y="shelf.y * 700 + 22"
            text-anchor="middle"
          >{{ shelf.code }}</text>
        </g>

        <g
          v-for="facility in facilities"
          :key="`facility-${facility.id}`"
          class="facility"
          :class="`facility-${(facility.type || '').toLowerCase()}`"
        >
          <circle :cx="facility.x * 1000" :cy="facility.y * 700" r="13">
            <title>{{ facility.name }} · {{ facility.status === 'MAINTENANCE' ? '维护中' : '可用' }}</title>
          </circle>
          <text
            :x="facility.x * 1000"
            :y="facility.y * 700 + 4"
            text-anchor="middle"
            class="facility-mark"
          >{{ facilityMark(facility.type) }}</text>
          <text
            :x="facility.x * 1000"
            :y="facility.y * 700 + 27"
            text-anchor="middle"
            class="facility-name"
          >{{ facility.name }}</text>
        </g>
      </svg>

      <div class="map-corner">
        <span class="floor-badge">{{ floor?.name || '楼层' }}</span>
        <span class="compass"><i>N</i><b></b></span>
      </div>

      <div class="legend">
        <span><i class="swatch open"></i>开放中</span>
        <span><i class="swatch restricted"></i>限馆员</span>
        <span><i class="swatch closed"></i>已关闭</span>
        <span><i class="swatch shelf"></i>书架</span>
        <span><i class="swatch facility"></i>设施</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { openStateLabel } from '../utils/format'

const props = defineProps({
  floor: { type: Object, default: null },
  areas: { type: Array, default: () => [] },
  selectedId: { type: [Number, String], default: null }
})

defineEmits(['select'])

const parsedAreas = computed(() =>
  (props.areas || [])
    .map((area) => ({ ...area, pts: parsePolygon(area.polygon) }))
    .filter((area) => area.pts.length >= 3)
)

const shelves = computed(() =>
  (props.areas || []).flatMap((area) =>
    (area.shelves || []).map((shelf) => ({
      ...shelf,
      x: Number(shelf.x ?? 0),
      y: Number(shelf.y ?? 0)
    }))
  )
)

const facilities = computed(() =>
  (props.areas || []).flatMap((area) =>
    (area.facilities || []).map((facility) => ({
      ...facility,
      x: Number(facility.x ?? 0),
      y: Number(facility.y ?? 0)
    }))
  )
)

function parsePolygon(raw) {
  if (!raw) return []
  try {
    const data = JSON.parse(raw)
    if (!Array.isArray(data)) return []
    return data
      .filter((point) => Array.isArray(point) && point.length >= 2)
      .map((point) => [Number(point[0]), Number(point[1])])
  } catch {
    return []
  }
}

function pointsAttr(points) {
  return points.map(([x, y]) => `${(x * 1000).toFixed(1)},${(y * 700).toFixed(1)}`).join(' ')
}

function centroid(points) {
  const sum = points.reduce((acc, point) => [acc[0] + point[0], acc[1] + point[1]], [0, 0])
  return {
    x: (sum[0] / points.length) * 1000,
    y: (sum[1] / points.length) * 700
  }
}

function facilityMark(type) {
  return {
    PRINTER: '印',
    WATER: '水',
    POWER: '电',
    SERVICE: '台',
    SELF_SERVICE: '自',
    SEAT: '座'
  }[type] || '·'
}
</script>

<style scoped>
.floor-map {
  width: 100%;
}

.map-stage {
  position: relative;
  border-radius: 20px;
  overflow: hidden;
  background: #fbf8f1;
  border: 1px solid var(--line);
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.6);
}

svg {
  display: block;
  width: 100%;
  height: auto;
}

.area-group {
  cursor: pointer;
}

.area-shape {
  stroke-width: 2;
  transition: fill 0.2s ease, stroke 0.2s ease;
}

.area-shape.open {
  fill: rgba(47, 107, 91, 0.16);
  stroke: rgba(47, 107, 91, 0.62);
}

.area-shape.restricted {
  fill: rgba(198, 161, 91, 0.2);
  stroke: rgba(169, 129, 58, 0.7);
}

.area-shape.closed {
  fill: rgba(113, 128, 121, 0.14);
  stroke: rgba(113, 128, 121, 0.5);
}

.area-group:hover .area-shape {
  fill: rgba(198, 161, 91, 0.3);
  stroke: var(--gold-deep);
}

.area-shape.selected {
  stroke: var(--gold-deep);
  stroke-width: 3;
}

.area-glow {
  fill: none;
  stroke: var(--gold);
  stroke-width: 6;
  opacity: 0.55;
  animation: areaPulse 1.8s ease-in-out infinite;
  pointer-events: none;
}

@keyframes areaPulse {
  0%,
  100% {
    opacity: 0.12;
    stroke-width: 4;
  }
  50% {
    opacity: 0.6;
    stroke-width: 9;
  }
}

.area-label {
  fill: var(--pine);
  font-size: 16px;
  font-weight: 600;
  font-family: var(--font-serif);
  letter-spacing: 0.04em;
  pointer-events: none;
  text-shadow: 0 1px 2px rgba(255, 255, 255, 0.9);
}

.shelf rect {
  fill: #c6a15b;
  stroke: #a9813a;
  stroke-width: 1;
  opacity: 0.92;
}

.shelf text {
  fill: #8a6a31;
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.05em;
  pointer-events: none;
}

.facility circle {
  fill: var(--pine);
  stroke: #fff;
  stroke-width: 2.5;
}

.facility-mark {
  fill: #fff;
  font-size: 10px;
  font-weight: 700;
  pointer-events: none;
}

.facility-name {
  fill: #59665f;
  font-size: 9px;
  pointer-events: none;
}

.facility-printer circle {
  fill: #a9813a;
}

.facility-water circle {
  fill: #487b93;
}

.facility-power circle {
  fill: #a56a3a;
}

.facility-service circle {
  fill: #2f6b5b;
}

.facility-self_service circle {
  fill: #6b5a86;
}

.map-corner {
  position: absolute;
  top: 16px;
  left: 16px;
  display: flex;
  align-items: center;
  gap: 10px;
}

.floor-badge {
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(15, 61, 52, 0.88);
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.08em;
  backdrop-filter: blur(6px);
}

.compass {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid var(--line);
  font-size: 10px;
  color: var(--gold-deep);
  font-weight: 700;
}

.compass b {
  width: 0;
  height: 0;
  border-left: 4px solid transparent;
  border-right: 4px solid transparent;
  border-bottom: 8px solid var(--gold-deep);
}

.legend {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 14px;
  padding: 11px 16px;
  border-top: 1px solid var(--line);
  background: rgba(255, 255, 255, 0.55);
  font-size: 11px;
  color: var(--muted);
}

.legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.swatch {
  width: 13px;
  height: 13px;
  border-radius: 4px;
  display: inline-block;
}

.swatch.open {
  background: rgba(47, 107, 91, 0.3);
  border: 1px solid rgba(47, 107, 91, 0.7);
}

.swatch.restricted {
  background: rgba(198, 161, 91, 0.35);
  border: 1px solid rgba(169, 129, 58, 0.7);
}

.swatch.closed {
  background: rgba(113, 128, 121, 0.24);
  border: 1px solid rgba(113, 128, 121, 0.55);
}

.swatch.shelf {
  background: #c6a15b;
  border: 1px solid #a9813a;
}

.swatch.facility {
  background: var(--pine);
  border-radius: 50%;
}
</style>
