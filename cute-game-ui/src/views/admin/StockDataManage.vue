<template>
  <div class="stock-data-manage">
    <div class="manage-grid">
      <div class="manage-section">
        <h3>📥 数据下载</h3>
        <el-date-picker v-model="downloadDate" type="date" placeholder="选择日期" format="YYYY-MM-DD"
          value-format="YYYY-MM-DD" style="width: 100%" />
        <el-switch v-model="downloadOverwrite" active-text="覆盖" inactive-text="跳过" style="margin-top: 8px" />
        <el-button type="primary" @click="downloadData" :loading="downloading" style="margin-top: 8px; width: 100%">
          {{ downloading ? '下载中...' : '下载数据' }}
        </el-button>
        <div v-if="taskStatus" style="margin-top: 8px; font-size: 0.85rem; color: #888">
          <div>状态: <strong :style="{ color: taskStatus.status === 'completed' ? '#67c23a' : taskStatus.status === 'failed' ? '#f56c6c' : taskStatus.status === 'completed_with_errors' ? '#e6a23c' : '#409eff' }">{{ taskStatus.status }}</strong> | {{ taskStatus.message || '' }}</div>
          <div v-if="taskStatus.records">记录数: {{ taskStatus.records }}</div>
          <div v-if="taskStatus.errors && taskStatus.errors.length > 0" style="margin-top: 4px; color: #f56c6c; max-height: 120px; overflow-y: auto;">
            <div v-for="(err, idx) in taskStatus.errors" :key="idx">{{ err }}</div>
          </div>
        </div>
      </div>
      <div class="manage-section">
        <h3>📊 数据概览</h3>
        <div style="font-size: 0.85rem; color: #606266; line-height: 2">
          <div>数据源: <strong>AKShare</strong>（无需Cookie）</div>
          <div>支持接口: 行情/涨停/跌停/炸板/板块/资金/龙虎榜/融资融券/强势股/大宗交易/盘中异动/个股体检</div>
          <div>定时下载: 每日 15:35 自动执行</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, shallowRef } from 'vue'
import dayjs from 'dayjs'
import request from '@/utils/request'

const downloadDate = ref(dayjs().format('YYYY-MM-DD'))
const downloadOverwrite = ref(false)
const downloading = ref(false)
const taskStatus = shallowRef(null)

const downloadData = async () => {
  downloading.value = true
  taskStatus.value = null
  try {
    const res = await request.post('/api/stock/download/daily-stock', { date: downloadDate.value, data_type: 'stock', overwrite: downloadOverwrite.value })
    const taskId = res?.task_id
    if (taskId) {
      const poll = setInterval(async () => {
        try {
          const s = await request.get('/api/stock/download/task-status', { params: { task_id: taskId } })
          taskStatus.value = s
          if (s?.status === 'completed' || s?.status === 'failed' || s?.status === 'completed_with_errors') {
            clearInterval(poll)
            downloading.value = false
          }
        } catch (e) { clearInterval(poll); downloading.value = false }
      }, 2000)
    } else { downloading.value = false }
  } catch (e) { downloading.value = false }
}
</script>

<style scoped>
.stock-data-manage {
  padding: 8px 0;
}
.manage-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}
.manage-section {
  background: #fff;
  border-radius: 12px;
  padding: 20px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
}
.manage-section h3 {
  margin: 0 0 12px;
  font-size: 1rem;
  color: #2d2d3a;
}
</style>
