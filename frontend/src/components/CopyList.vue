<template>
  <div class="copy-list">
    <table class="table">
      <thead>
        <tr>
          <th>条码</th>
          <th>状态</th>
          <th>楼层 / 区域</th>
          <th>书架</th>
          <th class="right">操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="copy in copies" :key="copy.id">
          <td><span class="mono barcode">{{ copy.barcode }}</span></td>
          <td>
            <span class="badge" :class="statusClass(copy.status)">
              {{ statusLabel(copy.status) }}
            </span>
          </td>
          <td>
            <template v-if="copy.floorName">
              <span class="location">{{ copy.floorName }}</span>
              <span class="sep">·</span>
              <span class="muted">{{ copy.areaName || '未分配区域' }}</span>
            </template>
            <span v-else class="muted tiny">未上架</span>
          </td>
          <td>
            <span v-if="copy.shelfCode" class="shelf-chip">
              <AppIcon name="shelf" :size="13" />
              {{ copy.shelfCode }}
            </span>
            <span v-else class="muted tiny">—</span>
          </td>
          <td class="right">
            <button
              class="btn btn-outline btn-sm"
              :disabled="!copy.floorId"
              @click="$emit('locate', copy)"
            >
              <AppIcon name="pin" :size="14" />
              定位
            </button>
          </td>
        </tr>
        <tr v-if="!copies.length">
          <td colspan="5">
            <div class="empty-inline">尚未登记副本，馆员可在管理端补充。</div>
          </td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup>
import AppIcon from './AppIcon.vue'

defineProps({
  copies: { type: Array, default: () => [] }
})

defineEmits(['locate'])

function statusLabel(status) {
  return {
    AVAILABLE: '可借',
    BORROWED: '已借出',
    MAINTENANCE: '维护中'
  }[status] || status
}

function statusClass(status) {
  return {
    AVAILABLE: 'badge-ok',
    BORROWED: 'badge-warn',
    MAINTENANCE: 'badge-muted'
  }[status] || 'badge-muted'
}
</script>

<style scoped>
.barcode {
  font-size: 13px;
  font-weight: 600;
  color: var(--pine);
  letter-spacing: 0.08em;
}

.location {
  font-weight: 600;
  color: var(--ink-soft);
}

.sep {
  margin: 0 6px;
  color: var(--line-strong);
}

.shelf-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 3px 9px;
  border-radius: 7px;
  background: var(--gold-soft);
  color: var(--gold-deep);
  font-size: 12px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.right {
  text-align: right;
}

.empty-inline {
  padding: 26px 0;
  text-align: center;
  color: var(--muted);
  font-size: 13px;
}
</style>
