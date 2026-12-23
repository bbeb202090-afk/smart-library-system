<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    :stroke-width="strokeWidth"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <path v-for="(d, index) in paths" :key="index" :d="d" />
  </svg>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, required: true },
  size: { type: [Number, String], default: 18 },
  strokeWidth: { type: [Number, String], default: 1.8 }
})

const icons = {
  book: [
    'M4 19.5A2.5 2.5 0 0 1 6.5 17H20',
    'M6.5 2H20v20H6.5A2.5 2.5 0 0 1 4 19.5v-15A2.5 2.5 0 0 1 6.5 2z'
  ],
  loan: [
    'M17 1l4 4-4 4',
    'M3 11V9a4 4 0 0 1 4-4h14',
    'M7 23l-4-4 4-4',
    'M21 13v2a4 4 0 0 1-4 4H3'
  ],
  map: ['M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3z', 'M9 3v15', 'M15 6v15'],
  calendar: ['M3 5h18v18H3z', 'M8 1v6', 'M16 1v6', 'M3 10h18'],
  sparkles: [
    'M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z',
    'M19 15l.9 2.1L22 18l-2.1.9L19 21l-.9-2.1L16 18l2.1-.9z'
  ],
  search: ['M18 11a7 7 0 1 1-14 0 7 7 0 0 1 14 0', 'M21 21l-4.3-4.3'],
  user: ['M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2', 'M16 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0'],
  users: [
    'M17 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2',
    'M13 7a4 4 0 1 1-8 0 4 4 0 0 1 8 0',
    'M23 21v-2a4 4 0 0 0-3-3.87',
    'M16 3.13a4 4 0 0 1 0 7.75'
  ],
  logout: ['M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4', 'M16 17l5-5-5-5', 'M21 12H9'],
  plus: ['M12 5v14', 'M5 12h14'],
  edit: [
    'M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7',
    'M18.5 2.5a2.1 2.1 0 0 1 3 3L12 15l-4 1 1-4z'
  ],
  arrowRight: ['M5 12h14', 'M12 5l7 7-7 7'],
  arrowLeft: ['M19 12H5', 'M12 19l-7-7 7-7'],
  check: ['M20 6L9 17l-5-5'],
  clock: ['M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0', 'M12 7v5l3 2'],
  pin: [
    'M21 10c0 7-9 12-9 12S3 17 3 10a9 9 0 0 1 18 0z',
    'M15 10a3 3 0 1 1-6 0 3 3 0 0 1 6 0'
  ],
  printer: [
    'M6 9V2h12v7',
    'M6 18H4a2 2 0 0 1-2-2v-5a2 2 0 0 1 2-2h16a2 2 0 0 1 2 2v5a2 2 0 0 1-2 2h-2',
    'M6 14h12v8H6z'
  ],
  water: ['M12 2.7l5.7 6.4a8 8 0 1 1-11.4 0z'],
  power: ['M18.4 6.6a9 9 0 1 1-12.8 0', 'M12 2v8'],
  service: [
    'M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9',
    'M13.7 21a2 2 0 0 1-3.4 0'
  ],
  grid: ['M3 3h7v7H3z', 'M14 3h7v7h-7z', 'M14 14h7v7h-7z', 'M3 14h7v7H3z'],
  close: ['M18 6L6 18', 'M6 6l12 12'],
  chevronDown: ['M6 9l6 6 6-6'],
  dashboard: ['M3 3h7v9H3z', 'M14 3h7v5h-7z', 'M14 12h7v9h-7z', 'M3 16h7v5H3z'],
  copy: ['M9 9h13v13H9z', 'M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1'],
  lock: ['M3 11h18v11H3z', 'M7 11V7a5 5 0 0 1 10 0v4'],
  star: ['M12 2l3 6.5 7 .8-5 5 1.4 7-6.4-3.5L5.6 21 7 14 2 9.3l7-.8z'],
  menu: ['M3 6h18', 'M3 12h18', 'M3 18h18'],
  filter: ['M22 3H2l8 9.5V19l4 2v-8.5z'],
  refresh: [
    'M23 4v6h-6',
    'M1 20v-6h6',
    'M3.5 9a9 9 0 0 1 14.9-3.4L23 10',
    'M1 14l4.6 4.4A9 9 0 0 0 20.5 15'
  ],
  warning: ['M12 2L1 21h22z', 'M12 9v5', 'M12 18h.01'],
  info: ['M21 12a9 9 0 1 1-18 0 9 9 0 0 1 18 0', 'M12 11v5', 'M12 8h.01'],
  shelf: ['M3 3h18v18H3z', 'M3 9h18', 'M3 15h18', 'M8 3v6', 'M15 9v6', 'M9 15v6'],
  seat: ['M5 10V6a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v4', 'M3 10h18v6H3z', 'M6 16v5', 'M18 16v5'],
  building: [
    'M4 21V4a1 1 0 0 1 1-1h14a1 1 0 0 1 1 1v17',
    'M2 21h20',
    'M8 7h2',
    'M14 7h2',
    'M8 11h2',
    'M14 11h2',
    'M8 15h2',
    'M14 15h2',
    'M10 21v-3h4v3'
  ],
  shield: [
    'M12 2l8 3v6c0 5-3.4 9-8 11-4.6-2-8-6-8-11V5z',
    'M9 12l2 2 4-4'
  ],
  swap: [
    'M7 4l-4 4 4 4',
    'M3 8h13a4 4 0 0 1 4 4',
    'M17 20l4-4-4-4',
    'M21 16H8a4 4 0 0 1-4-4'
  ],
  return: [
    'M9 14L4 9l5-5',
    'M4 9h10a6 6 0 0 1 6 6v4'
  ],
  scan: [
    'M3 7V5a2 2 0 0 1 2-2h2',
    'M17 3h2a2 2 0 0 1 2 2v2',
    'M21 17v2a2 2 0 0 1-2 2h-2',
    'M7 21H5a2 2 0 0 1-2-2v-2',
    'M7 8v8',
    'M11 8v8',
    'M15 8v8'
  ],
  door: [
    'M4 21V4a1 1 0 0 1 1-1h9a1 1 0 0 1 1 1v17',
    'M3 21h12',
    'M13 3l4 2v16l-4-2',
    'M11 12h.01'
  ],
  lockOpen: [
    'M3 11h18v11H3z',
    'M7 11V7a5 5 0 0 1 9.9-1'
  ],
  list: ['M8 6h13', 'M8 12h13', 'M8 18h13', 'M3 6h.01', 'M3 12h.01', 'M3 18h.01']
}

const paths = computed(() => icons[props.name] || icons.info)
</script>
