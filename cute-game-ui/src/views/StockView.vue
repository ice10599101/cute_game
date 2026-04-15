<template>
  <div class="stock-container">
    <div class="stock-header">
      <h1>📈 萌友股票</h1>
      <div class="header-right">
        <span class="data-source-tag">🟢 AKShare</span>
        <el-date-picker v-model="currentDate" type="date" placeholder="选择日期" format="YYYY-MM-DD"
          value-format="YYYY-MM-DD" :clearable="false" style="width: 160px" />
      </div>
    </div>

    <el-tabs v-model="activeTab" class="stock-tabs">
      <!-- ==================== 市场总览 ==================== -->
      <el-tab-pane label="📊 市场总览" name="dashboard">
        <div class="index-cards" v-if="indexQuotes.length">
          <div v-for="idx in indexQuotes" :key="idx.code" class="index-card"
               :class="idx.change_pct >= 0 ? 'up' : 'down'">
            <div class="idx-name">{{ idx.name }}</div>
            <div class="idx-price">{{ idx.close_price?.toFixed(2) }}</div>
            <div class="idx-change">{{ idx.change_pct >= 0 ? '+' : '' }}{{ idx.change_pct?.toFixed(2) }}%</div>
          </div>
        </div>

        <div class="stat-cards" v-if="overview">
          <div class="stat-card up"><div class="stat-val">{{ overview.up_count }}</div><div class="stat-label">上涨</div></div>
          <div class="stat-card down"><div class="stat-val">{{ overview.down_count }}</div><div class="stat-label">下跌</div></div>
          <div class="stat-card flat"><div class="stat-val">{{ overview.flat_count }}</div><div class="stat-label">平盘</div></div>
          <div class="stat-card limit-up"><div class="stat-val">{{ overview.limit_up_count }}</div><div class="stat-label">涨停</div></div>
          <div class="stat-card limit-down"><div class="stat-val">{{ overview.limit_down_count }}</div><div class="stat-label">跌停</div></div>
          <div class="stat-card avg"><div class="stat-val">{{ overview.avg_change?.toFixed(2) }}%</div><div class="stat-label">平均涨幅</div></div>
        </div>

        <div class="sentiment-gauge" v-if="sentimentData?.has_data">
          <div class="gauge-card">
            <div class="gauge-header">
              <span class="gauge-title">市场情绪</span>
              <span class="gauge-label" :style="{color: sentimentData.sentiment_color}">{{ sentimentData.sentiment_label }}</span>
            </div>
            <div class="gauge-bar-bg">
              <div class="gauge-bar" :style="{width: sentimentData.fear_greed_index + '%', background: sentimentData.sentiment_color}"></div>
            </div>
            <div class="gauge-labels"><span>恐惧 0</span><span>贪婪 100</span></div>
            <div class="gauge-stats">
              <div class="gs-item"><span class="gs-label">上涨占比</span><span class="gs-val">{{ sentimentData.up_ratio }}%</span></div>
              <div class="gs-item"><span class="gs-label">涨跌停比</span><span class="gs-val">{{ sentimentData.zt_dt_ratio }}</span></div>
              <div class="gs-item"><span class="gs-label">涨超3%占比</span><span class="gs-val">{{ sentimentData.market_breadth }}%</span></div>
              <div class="gs-item"><span class="gs-label">平均成交额</span><span class="gs-val">{{ sentimentData.avg_amount }}亿</span></div>
            </div>
          </div>
        </div>

        <div class="chart-row" v-if="overview">
          <div class="chart-box"><h3>涨跌分布</h3><v-chart :option="pieOption" autoresize style="height: 300px" /></div>
          <div class="chart-box">
            <h3>概念板块 TOP10</h3>
            <v-chart v-if="sectorData?.top_concepts?.length" :option="conceptTopOption" autoresize style="height: 300px" />
            <div v-else class="empty-tip" style="padding: 80px 0">暂无概念板块数据，请先下载当日数据</div>
          </div>
        </div>
        <div class="chart-row" v-if="sectorData">
          <div class="chart-box">
            <h3>行业涨幅 TOP10</h3>
            <v-chart v-if="sectorData?.top_industries?.length" :option="industryUpOption" autoresize style="height: 300px" />
            <div v-else class="empty-tip" style="padding: 80px 0">暂无行业板块数据</div>
          </div>
          <div class="chart-box">
            <h3>行业跌幅 TOP10</h3>
            <v-chart v-if="sectorData?.bottom_industries?.length" :option="industryDownOption" autoresize style="height: 300px" />
            <div v-else class="empty-tip" style="padding: 80px 0">暂无行业板块数据</div>
          </div>
        </div>
      </el-tab-pane>

      <!-- ==================== 盘中异动 ==================== -->
      <el-tab-pane label="⚡ 盘中异动" name="intradayChanges">
        <div class="search-bar">
          <el-select v-model="intradayFilter" style="width: 160px" placeholder="异动类型" clearable>
            <el-option label="全部" value="" />
            <el-option v-for="t in intradayData?.change_types || []" :key="t" :label="t" :value="t" />
          </el-select>
          <el-button type="primary" @click="loadIntradayChanges" :loading="intradayLoading">刷新数据</el-button>
          <span style="font-size: 0.85rem; color: #909399">数据来自东方财富实时异动</span>
        </div>
        <div class="stat-cards" v-if="intradayData?.has_data">
          <div class="stat-card limit-up"><div class="stat-val">{{ intradayData.count }}</div><div class="stat-label">异动总数</div></div>
          <div class="stat-card up"><div class="stat-val">{{ intradayData.list?.filter(i => i.change_pct > 0).length || 0 }}</div><div class="stat-label">上涨异动</div></div>
          <div class="stat-card down"><div class="stat-val">{{ intradayData.list?.filter(i => i.change_pct < 0).length || 0 }}</div><div class="stat-label">下跌异动</div></div>
        </div>
        <div v-else-if="intradayData && !intradayData.has_data" class="empty-tip">
          {{ intradayData.error || '暂无盘中异动数据（仅交易时段可用）' }}
        </div>
        <el-table :data="filteredIntradayList" stripe size="small" :max-height="600" class="compact-table">
          <el-table-column label="代码" width="80">
            <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="90" />
          <el-table-column label="异动类型" width="100">
            <template #default="{ row }">
              <el-tag :type="intradayTagType(row.change_type)" size="small" effect="dark">{{ row.change_type }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="涨跌幅%" width="85">
            <template #default="{ row }"><span :style="changeStyle(row.change_pct)">{{ fmtChangeVal(row.change_pct) }}</span></template>
          </el-table-column>
          <el-table-column label="最新价" width="80">
            <template #default="{ row }">{{ row.close_price?.toFixed(2) || '-' }}</template>
          </el-table-column>
          <el-table-column label="成交额(亿)" width="100">
            <template #default="{ row }">{{ row.amount != null ? row.amount.toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="成交量(手)" width="100">
            <template #default="{ row }">{{ row.volume != null ? (row.volume / 100).toFixed(0) : '-' }}</template>
          </el-table-column>
          <el-table-column label="换手率%" width="80">
            <template #default="{ row }">{{ row.turnover_rate != null ? row.turnover_rate.toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="time" label="异动时间" width="100" />
          <el-table-column prop="industry" label="行业" width="90" show-overflow-tooltip />
          <el-table-column label="操作" width="80">
            <template #default="{ row }">
              <el-button type="primary" size="small" link @click="showDiagnosis(row.code, row.name)">体检</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ==================== 股票查询 ==================== -->
      <el-tab-pane label="🔍 股票查询" name="search">
        <div class="search-bar">
          <el-input v-model="searchKeyword" placeholder="输入股票代码/名称/行业/概念" clearable @keyup.enter="doSearch" style="width: 300px" />
          <el-select v-model="searchSortBy" style="width: 140px">
            <el-option label="涨幅" value="close_change" /><el-option label="成交额" value="amount" />
            <el-option label="最新价" value="close_price" /><el-option label="成交量" value="volume" />
          </el-select>
          <el-select v-model="searchSortOrder" style="width: 100px">
            <el-option label="降序" value="desc" /><el-option label="升序" value="asc" />
          </el-select>
          <el-button type="primary" @click="doSearch">查询</el-button>
        </div>
        <el-table :data="searchResults" stripe size="small" :max-height="600" class="compact-table">
          <el-table-column label="代码" width="80">
            <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="90" />
          <el-table-column label="最新价" width="75">
            <template #default="{ row }">{{ row.close_price != null ? parseFloat(row.close_price).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="涨幅%" width="80">
            <template #default="{ row }"><span :style="changeStyle(row.close_change)">{{ fmtChangeVal(row.close_change) }}</span></template>
          </el-table-column>
          <el-table-column label="开盘%" width="75">
            <template #default="{ row }">{{ row.open_change != null ? fmtChangeVal(row.open_change) : '-' }}</template>
          </el-table-column>
          <el-table-column label="最高%" width="75">
            <template #default="{ row }">{{ row.high_change != null ? fmtChangeVal(row.high_change) : '-' }}</template>
          </el-table-column>
          <el-table-column label="最低%" width="75">
            <template #default="{ row }">{{ row.low_change != null ? fmtChangeVal(row.low_change) : '-' }}</template>
          </el-table-column>
          <el-table-column label="成交额(亿)" width="100">
            <template #default="{ row }">{{ row.amount != null ? parseFloat(row.amount).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="成交量(万手)" width="110">
            <template #default="{ row }">{{ row.volume != null ? parseFloat(row.volume).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="industry" label="行业" width="90" show-overflow-tooltip />
          <el-table-column label="操作" width="60">
            <template #default="{ row }">
              <el-button type="primary" size="small" link @click="showDiagnosis(row.code, row.name)">体检</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <!-- ==================== 涨停复盘 ==================== -->
      <el-tab-pane label="🚀 涨停复盘" name="limitUp">
        <div class="stat-cards" v-if="limitUpData">
          <div class="stat-card limit-up"><div class="stat-val">{{ limitUpData.limit_up_count }}</div><div class="stat-label">涨停数</div></div>
          <div class="stat-card down"><div class="stat-val">{{ limitUpData.broken_board_count }}</div><div class="stat-label">炸板数</div></div>
          <div class="stat-card avg">
            <div class="stat-val">{{ limitUpData.limit_up_count ? ((limitUpData.limit_up_count - limitUpData.broken_board_count) / limitUpData.limit_up_count * 100).toFixed(0) : 0 }}%</div>
            <div class="stat-label">封板率</div>
          </div>
        </div>

        <!-- 情绪温度计 -->
        <div class="sentiment-thermometer" v-if="prevLimitUpData?.has_data">
          <div class="thermo-card">
            <div class="thermo-header">
              <span class="thermo-title">🌡️ 情绪温度计</span>
              <span class="thermo-label" :style="{color: prevLimitUpData.avg_change >= 0 ? '#f56c6c' : '#67c23a'}">
                {{ prevLimitUpData.avg_change >= 0 ? '情绪偏暖' : '情绪偏冷' }}
              </span>
            </div>
            <div class="thermo-stats">
              <div class="ts-item">
                <span class="ts-label">昨日涨停今均收益</span>
                <span class="ts-val" :style="{color: prevLimitUpData.avg_change >= 0 ? '#f56c6c' : '#67c23a'}">
                  {{ prevLimitUpData.avg_change >= 0 ? '+' : '' }}{{ prevLimitUpData.avg_change?.toFixed(2) }}%
                </span>
              </div>
              <div class="ts-item">
                <span class="ts-label">昨日涨停今上涨率</span>
                <span class="ts-val" :style="{color: prevLimitUpData.up_ratio >= 50 ? '#f56c6c' : '#67c23a'}">
                  {{ prevLimitUpData.up_ratio?.toFixed(1) }}%
                </span>
              </div>
              <div class="ts-item">
                <span class="ts-label">昨日涨停今上涨</span>
                <span class="ts-val up">{{ prevLimitUpData.up_count }}</span>
              </div>
              <div class="ts-item">
                <span class="ts-label">昨日涨停总数</span>
                <span class="ts-val">{{ prevLimitUpData.count }}</span>
              </div>
            </div>
            <div class="thermo-bar-wrap">
              <div class="thermo-bar-bg">
                <div class="thermo-bar" :style="{
                  width: Math.min(Math.max((prevLimitUpData.avg_change + 10) / 20 * 100, 5), 100) + '%',
                  background: prevLimitUpData.avg_change >= 0 ? 'linear-gradient(90deg, #e6a23c, #f56c6c)' : 'linear-gradient(90deg, #409eff, #67c23a)'
                }"></div>
              </div>
              <div class="thermo-scale"><span>冰点 -10%</span><span>中性 0%</span><span>高潮 +10%</span></div>
            </div>
          </div>
        </div>

        <!-- 连板梯队图 -->
        <div class="board-ladder-section" v-if="boardLadder && Object.keys(boardLadder).length">
          <h3 style="margin: 16px 0 8px; color: #303133">🏆 连板梯队</h3>
          <div class="board-ladder">
            <div v-for="(stocks, days) in boardLadder" :key="days" class="ladder-row" :class="'ladder-' + days">
              <div class="ladder-level">
                <span class="ladder-days">{{ days }}连板</span>
                <span class="ladder-count">{{ stocks.length }}只</span>
              </div>
              <div class="ladder-names">
                <el-tag v-for="s in stocks" :key="s.code" size="small"
                  :type="parseInt(days) >= 5 ? 'danger' : parseInt(days) >= 3 ? 'warning' : 'info'"
                  effect="dark" class="ladder-tag" @click="showKline(s.code, s.name)">
                  {{ s.name }}<small v-if="s.industry"> · {{ s.industry }}</small>
                </el-tag>
              </div>
            </div>
          </div>
        </div>

        <div class="chart-row" v-if="limitUpData">
          <div class="chart-box"><h3>涨停类型分布</h3><v-chart :option="limitUpTypeOption" autoresize style="height: 280px" /></div>
          <div class="chart-box"><h3>行业分布 TOP10</h3><v-chart :option="limitUpIndustryOption" autoresize style="height: 280px" /></div>
        </div>
        <h3 style="margin: 16px 0 8px">涨停股票</h3>
        <el-table :data="limitUpData?.limit_up_list || []" stripe size="small" :max-height="400" class="compact-table">
          <el-table-column label="代码" width="80">
            <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="90" />
          <el-table-column label="涨幅%" width="80">
            <template #default="{ row }"><span :style="changeStyle(row.close_change)">{{ fmtChangeVal(row.close_change) }}</span></template>
          </el-table-column>
          <el-table-column prop="limit_type" label="类型" width="80" />
          <el-table-column prop="consecutive_days" label="连板" width="60" />
          <el-table-column prop="first_time" label="首封时间" width="90" />
          <el-table-column prop="open_count" label="开板" width="60" />
          <el-table-column label="封单额(亿)" width="100">
            <template #default="{ row }">{{ row.seal_amount != null ? row.seal_amount.toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="成交额(亿)" width="100">
            <template #default="{ row }">{{ row.amount != null ? row.amount.toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="换手率%" width="80">
            <template #default="{ row }">{{ row.turnover_rate != null ? row.turnover_rate.toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column prop="industry" label="行业" width="90" show-overflow-tooltip />
          <el-table-column label="操作" width="60">
            <template #default="{ row }">
              <el-button type="primary" size="small" link @click="showDiagnosis(row.code, row.name)">体检</el-button>
            </template>
          </el-table-column>
        </el-table>
        <template v-if="limitUpData?.broken_board_list?.length">
          <h3 style="margin: 16px 0 8px">炸板股票</h3>
          <el-table :data="limitUpData.broken_board_list" stripe size="small" :max-height="300" class="compact-table">
            <el-table-column label="代码" width="80">
              <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
            </el-table-column>
            <el-table-column prop="name" label="名称" width="90" />
            <el-table-column label="涨幅%" width="80">
              <template #default="{ row }"><span :style="changeStyle(row.close_change)">{{ fmtChangeVal(row.close_change) }}</span></template>
            </el-table-column>
            <el-table-column label="涨停价" width="80">
              <template #default="{ row }">{{ row.limit_price ?? '-' }}</template>
            </el-table-column>
            <el-table-column prop="first_time" label="首封时间" width="90" />
            <el-table-column prop="open_count" label="开板" width="60" />
            <el-table-column prop="board_info" label="涨停统计" width="80" />
            <el-table-column label="成交额(亿)" width="100">
              <template #default="{ row }">{{ row.amount != null ? row.amount.toFixed(2) : '-' }}</template>
            </el-table-column>
            <el-table-column label="换手率%" width="80">
              <template #default="{ row }">{{ row.turnover_rate != null ? row.turnover_rate.toFixed(2) : '-' }}</template>
            </el-table-column>
            <el-table-column label="振幅%" width="75">
              <template #default="{ row }">{{ row.amplitude != null ? row.amplitude.toFixed(2) : '-' }}</template>
            </el-table-column>
            <el-table-column prop="industry" label="行业" width="90" show-overflow-tooltip />
          </el-table>
        </template>

        <!-- 昨日涨停今日表现 -->
        <template v-if="prevLimitUpData?.has_data && prevLimitUpData.list?.length">
          <h3 style="margin: 16px 0 8px">📉 昨日涨停今日表现</h3>
          <el-table :data="prevLimitUpData.list" stripe size="small" :max-height="400" class="compact-table">
            <el-table-column label="代码" width="80">
              <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
            </el-table-column>
            <el-table-column prop="name" label="名称" width="90" />
            <el-table-column label="今日涨幅%" width="95">
              <template #default="{ row }"><span :style="changeStyle(row.change_pct)">{{ fmtChangeVal(row.change_pct) }}</span></template>
            </el-table-column>
            <el-table-column label="最新价" width="80">
              <template #default="{ row }">{{ row.close_price?.toFixed(2) || '-' }}</template>
            </el-table-column>
            <el-table-column prop="consecutive_days" label="连板数" width="75" />
            <el-table-column prop="industry" label="行业" width="90" show-overflow-tooltip />
          </el-table>
        </template>
      </el-tab-pane>

      <!-- ==================== 板块热力图 ==================== -->
      <el-tab-pane label="🗺️ 板块热力图" name="sectorHeatmap">
        <div class="search-bar">
          <el-radio-group v-model="heatmapType" size="small" @change="loadSectorHeatmap">
            <el-radio-button value="industry">行业板块</el-radio-button>
            <el-radio-button value="concept">概念板块</el-radio-button>
          </el-radio-group>
          <el-radio-group v-model="heatmapSizeBy" size="small">
            <el-radio-button value="change_pct">按涨跌幅着色</el-radio-button>
            <el-radio-button value="net_inflow">按资金流入着色</el-radio-button>
          </el-radio-group>
        </div>
        <div v-if="heatmapData">
          <v-chart :option="treemapOption" autoresize style="height: 550px" />
        </div>
        <div v-else class="empty-tip">暂无板块热力图数据，请先下载当日数据</div>

        <!-- 板块涨跌排行 -->
        <div class="chart-row" v-if="sectorData" style="margin-top: 16px">
          <div class="chart-box">
            <h3>行业涨幅 TOP20</h3>
            <v-chart v-if="sectorData?.top_industries?.length" :option="sectorIndustryUpOption" autoresize style="height: 400px" />
            <div v-else class="empty-tip" style="padding: 120px 0">暂无行业板块数据</div>
          </div>
          <div class="chart-box">
            <h3>概念涨幅 TOP20</h3>
            <v-chart v-if="sectorData?.top_concepts?.length" :option="sectorConceptUpOption" autoresize style="height: 400px" />
            <div v-else class="empty-tip" style="padding: 120px 0">暂无概念板块数据</div>
          </div>
        </div>
        <div class="chart-row" v-if="sectorData">
          <div class="chart-box">
            <h3>行业跌幅 TOP20</h3>
            <v-chart v-if="sectorData?.bottom_industries?.length" :option="sectorIndustryDownOption" autoresize style="height: 400px" />
            <div v-else class="empty-tip" style="padding: 120px 0">暂无行业板块数据</div>
          </div>
          <div class="chart-box">
            <h3>概念跌幅 TOP20</h3>
            <v-chart v-if="sectorData?.bottom_concepts?.length" :option="sectorConceptDownOption" autoresize style="height: 400px" />
            <div v-else class="empty-tip" style="padding: 120px 0">暂无概念板块数据</div>
          </div>
        </div>
      </el-tab-pane>

      <!-- ==================== 资金流向 ==================== -->
      <el-tab-pane label="💰 资金流向" name="capitalFlow">
        <div class="stat-cards" v-if="capitalData">
          <div class="stat-card up"><div class="stat-val">{{ fmtNum2(capitalData.total_inflow) }}亿</div><div class="stat-label">总流入</div></div>
          <div class="stat-card down"><div class="stat-val">{{ fmtNum2(capitalData.total_outflow) }}亿</div><div class="stat-label">总流出</div></div>
          <div class="stat-card" :class="(capitalData.net_inflow ?? 0) >= 0 ? 'up' : 'down'">
            <div class="stat-val">{{ fmtNum2(capitalData.net_inflow) }}亿</div><div class="stat-label">净流入</div>
          </div>
        </div>
        <div v-else class="empty-tip">暂无资金流向数据，请先下载当日数据</div>
        <div class="chart-row" v-if="capitalData">
          <div class="chart-box"><h3>行业资金流向 TOP20</h3><v-chart :option="capitalIndustryOption" autoresize style="height: 450px" /></div>
          <div class="chart-box"><h3>概念资金流向 TOP20</h3><v-chart :option="capitalConceptOption" autoresize style="height: 450px" /></div>
        </div>
      </el-tab-pane>

      <!-- ==================== 龙虎榜 ==================== -->
      <el-tab-pane label="🐉 龙虎榜" name="dragonTiger">
        <div class="stat-cards" v-if="dragonTigerData?.count > 0">
          <div class="stat-card up"><div class="stat-val">{{ dragonTigerData.count }}</div><div class="stat-label">上榜个股</div></div>
          <div class="stat-card avg"><div class="stat-val">{{ fmtNum2(dragonTigerData.total_buy) }}亿</div><div class="stat-label">总买入</div></div>
          <div class="stat-card down"><div class="stat-val">{{ fmtNum2(dragonTigerData.total_sell) }}亿</div><div class="stat-label">总卖出</div></div>
          <div class="stat-card" :class="dragonTigerData.total_net_buy >= 0 ? 'up' : 'down'">
            <div class="stat-val">{{ fmtNum2(dragonTigerData.total_net_buy) }}亿</div><div class="stat-label">净买入</div>
          </div>
        </div>
        <div v-else-if="dragonTigerData" class="empty-tip">当日无龙虎榜数据</div>
        <el-table :data="dragonTigerData?.list || []" stripe size="small" :max-height="600" class="compact-table">
          <el-table-column label="代码" width="80">
            <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="90" />
          <el-table-column label="涨幅%" width="80">
            <template #default="{ row }"><span :style="changeStyle(row.close_change)">{{ fmtChangeVal(row.close_change) }}</span></template>
          </el-table-column>
          <el-table-column label="净买入(亿)" width="100">
            <template #default="{ row }"><span :class="row.net_buy >= 0 ? 'up' : 'down'">{{ row.net_buy?.toFixed(2) }}</span></template>
          </el-table-column>
          <el-table-column label="买入(亿)" width="90">
            <template #default="{ row }">{{ row.buy_amount?.toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="卖出(亿)" width="90">
            <template #default="{ row }">{{ row.sell_amount?.toFixed(2) }}</template>
          </el-table-column>
          <el-table-column prop="reason" label="上榜原因" min-width="120" show-overflow-tooltip />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button type="primary" size="small" link @click="showLhbStatistic(row.code, row.name)">上榜统计</el-button>
              <el-button type="primary" size="small" link @click="showDiagnosis(row.code, row.name)">体检</el-button>
            </template>
          </el-table-column>
        </el-table>
        <template v-if="selectedLhb?.buy_seats?.length || selectedLhb?.sell_seats?.length">
          <div class="seat-detail">
            <div class="seat-col">
              <h4>买入席位</h4>
              <div v-for="(s, i) in selectedLhb.buy_seats" :key="'b'+i" class="seat-item">
                <span class="seat-name">{{ s.name }}</span>
                <span class="seat-amount up">{{ s.amount?.toFixed(2) }}亿</span>
              </div>
            </div>
            <div class="seat-col">
              <h4>卖出席位</h4>
              <div v-for="(s, i) in selectedLhb.sell_seats" :key="'s'+i" class="seat-item">
                <span class="seat-name">{{ s.name }}</span>
                <span class="seat-amount down">{{ s.amount?.toFixed(2) }}亿</span>
              </div>
            </div>
          </div>
        </template>
      </el-tab-pane>

      <!-- ==================== 融资融券 ==================== -->
      <el-tab-pane label="🏦 融资融券" name="marginTrading">
        <div v-if="!marginData?.has_data" class="empty-tip">暂无融资融券数据</div>
        <template v-else>
          <!-- 概览统计卡片 -->
          <div class="stat-cards">
            <div class="stat-card up"><div class="stat-val">{{ fmtNum2(marginData.total_rz_balance) }}亿</div><div class="stat-label">融资余额</div></div>
            <div class="stat-card down"><div class="stat-val">{{ fmtNum2(marginData.total_rq_balance) }}亿</div><div class="stat-label">融券余额</div></div>
            <div class="stat-card avg"><div class="stat-val">{{ fmtNum2(marginData.total_rzrq_balance) }}亿</div><div class="stat-label">两融余额</div></div>
            <div class="stat-card" :class="marginData.total_rz_buy >= 0 ? 'up' : 'down'">
              <div class="stat-val">{{ fmtNum2(marginData.total_rz_buy) }}亿</div><div class="stat-label">融资买入</div>
            </div>
            <div class="stat-card down"><div class="stat-val">{{ fmtNum2(marginData.total_rq_sell) }}亿</div><div class="stat-label">融券卖出</div></div>
          </div>

          <!-- 图表区域 -->
          <div class="chart-row">
            <div class="chart-box">
              <h3>两融余额结构</h3>
              <v-chart :option="marginStructureOption" autoresize style="height: 300px" />
            </div>
            <div class="chart-box">
              <h3>融资买入 vs 融券卖出</h3>
              <v-chart :option="marginFlowOption" autoresize style="height: 300px" />
            </div>
          </div>

          <!-- 融资买入TOP10 & 融券卖出TOP10 -->
          <div class="chart-row" v-if="marginData.rz_buy_top?.length || marginData.rq_sell_top?.length">
            <div class="chart-box">
              <h3>融资买入 TOP10</h3>
              <v-chart v-if="marginData.rz_buy_top?.length" :option="marginRzBuyOption" autoresize style="height: 320px" />
              <div v-else class="empty-tip" style="padding: 60px 0">暂无个股数据</div>
            </div>
            <div class="chart-box">
              <h3>融券卖出 TOP10</h3>
              <v-chart v-if="marginData.rq_sell_top?.length" :option="marginRqSellOption" autoresize style="height: 320px" />
              <div v-else class="empty-tip" style="padding: 60px 0">暂无个股数据</div>
            </div>
          </div>

          <!-- 个股明细表 -->
          <template v-if="marginData.list?.length">
            <h3 style="margin: 16px 0 8px; color: #606266">个股明细</h3>
            <el-table :data="marginData.list" stripe size="small" :max-height="400" class="compact-table">
              <el-table-column label="代码" width="80">
                <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
              </el-table-column>
              <el-table-column prop="name" label="名称" width="90" />
              <el-table-column label="融资余额(亿)" width="110">
                <template #default="{ row }">{{ row.rz_balance?.toFixed(2) }}</template>
              </el-table-column>
              <el-table-column label="融资买入(亿)" width="110">
                <template #default="{ row }"><span class="up">{{ row.rz_buy?.toFixed(2) }}</span></template>
              </el-table-column>
              <el-table-column label="融券余额(亿)" width="110">
                <template #default="{ row }">{{ row.rq_balance?.toFixed(2) }}</template>
              </el-table-column>
              <el-table-column label="融券卖出(亿)" width="110">
                <template #default="{ row }"><span class="down">{{ row.rq_sell?.toFixed(2) }}</span></template>
              </el-table-column>
              <el-table-column label="两融余额(亿)" width="110">
                <template #default="{ row }">{{ row.rzrq_balance?.toFixed(2) }}</template>
              </el-table-column>
            </el-table>
          </template>
        </template>
      </el-tab-pane>

      <!-- ==================== 强势股池 ==================== -->
      <el-tab-pane label="💪 强势股池" name="strongPool">
        <div v-if="!strongPoolData?.count" class="empty-tip">暂无强势股池数据</div>
        <template v-else>
          <!-- 概览统计卡片 -->
          <div class="stat-cards">
            <div class="stat-card limit-up"><div class="stat-val">{{ strongPoolData.count }}</div><div class="stat-label">强势股数量</div></div>
            <div class="stat-card avg"><div class="stat-val">{{ fmtNum2(strongPoolData.total_amount) }}亿</div><div class="stat-label">总成交额</div></div>
            <div class="stat-card up"><div class="stat-val">{{ strongPoolData.avg_change }}%</div><div class="stat-label">平均涨幅</div></div>
            <div class="stat-card"><div class="stat-val">{{ strongPoolData.avg_turnover }}%</div><div class="stat-label">平均换手率</div></div>
            <div class="stat-card limit-up" v-if="strongPoolData.up_count"><div class="stat-val">{{ strongPoolData.up_count }}</div><div class="stat-label">涨停级(≥9.9%)</div></div>
            <div class="stat-card up" v-if="strongPoolData.mid_count"><div class="stat-val">{{ strongPoolData.mid_count }}</div><div class="stat-label">大涨(5~9.9%)</div></div>
          </div>

          <!-- 图表区域 -->
          <div class="chart-row">
            <div class="chart-box">
              <h3>行业分布</h3>
              <v-chart v-if="strongPoolData.industry_dist?.length" :option="strongPoolIndustryOption" autoresize style="height: 300px" />
              <div v-else class="empty-tip" style="padding: 60px 0">暂无行业数据</div>
            </div>
            <div class="chart-box">
              <h3>涨幅 TOP10</h3>
              <v-chart v-if="strongPoolData.change_top?.length" :option="strongPoolChangeTopOption" autoresize style="height: 300px" />
              <div v-else class="empty-tip" style="padding: 60px 0">暂无数据</div>
            </div>
          </div>
          <div class="chart-row" style="margin-top: 12px">
            <div class="chart-box">
              <h3>成交额 TOP10</h3>
              <v-chart v-if="strongPoolData.amount_top?.length" :option="strongPoolAmountTopOption" autoresize style="height: 300px" />
              <div v-else class="empty-tip" style="padding: 60px 0">暂无数据</div>
            </div>
          </div>

          <!-- 个股明细表 -->
          <h3 style="margin: 16px 0 8px">个股明细</h3>
          <el-table :data="strongPoolData?.list || []" stripe size="small" :max-height="500" class="compact-table">
            <el-table-column label="代码" width="80">
              <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
            </el-table-column>
            <el-table-column prop="name" label="名称" width="90" />
            <el-table-column label="涨幅%" width="80">
              <template #default="{ row }"><span :style="changeStyle(row.close_change)">{{ fmtChangeVal(row.close_change) }}</span></template>
            </el-table-column>
            <el-table-column label="最新价" width="80">
              <template #default="{ row }">{{ row.latest_price?.toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="成交额(亿)" width="100">
              <template #default="{ row }">{{ row.amount?.toFixed(2) }}</template>
            </el-table-column>
            <el-table-column label="换手率%" width="85">
              <template #default="{ row }">{{ row.turnover_rate?.toFixed(2) }}</template>
            </el-table-column>
            <el-table-column prop="industry" label="行业" min-width="90" show-overflow-tooltip />
          </el-table>
        </template>
      </el-tab-pane>

      <!-- ==================== 大宗交易 ==================== -->
      <el-tab-pane label="📦 大宗交易" name="blockTrade">
        <div v-if="!blockTradeData?.has_data" class="empty-tip">暂无大宗交易数据</div>
        <template v-else>
          <!-- 概览统计卡片 -->
          <div class="stat-cards">
            <div class="stat-card avg"><div class="stat-val">{{ fmtNum2(blockTradeData.total_amount) }}亿</div><div class="stat-label">总成交额</div></div>
            <div class="stat-card up"><div class="stat-val">{{ fmtNum2(blockTradeData.premium_amount) }}亿</div><div class="stat-label">溢价成交</div></div>
            <div class="stat-card down"><div class="stat-val">{{ fmtNum2(blockTradeData.discount_amount) }}亿</div><div class="stat-label">折价成交</div></div>
            <div class="stat-card flat" v-if="blockTradeData.flat_amount"><div class="stat-val">{{ fmtNum2(blockTradeData.flat_amount) }}亿</div><div class="stat-label">平价成交</div></div>
            <div class="stat-card up" v-if="blockTradeData.premium_ratio != null"><div class="stat-val">{{ blockTradeData.premium_ratio?.toFixed(1) }}%</div><div class="stat-label">溢价占比</div></div>
            <div class="stat-card down" v-if="blockTradeData.discount_ratio != null"><div class="stat-val">{{ blockTradeData.discount_ratio?.toFixed(1) }}%</div><div class="stat-label">折价占比</div></div>
          </div>

          <!-- 图表区域 -->
          <div class="chart-row">
            <div class="chart-box">
              <h3>成交类型分布</h3>
              <v-chart :option="blockTradePieOption" autoresize style="height: 300px" />
            </div>
            <div class="chart-box">
              <h3>成交额 TOP10</h3>
              <v-chart v-if="blockTradeData.amount_top?.length" :option="blockTradeTopOption" autoresize style="height: 300px" />
              <div v-else class="empty-tip" style="padding: 60px 0">暂无个股明细数据</div>
            </div>
          </div>

          <!-- 个股明细表 -->
          <template v-if="blockTradeData.list?.length">
            <h3 style="margin: 16px 0 8px; color: #606266">交易明细</h3>
            <el-table :data="blockTradeData.list" stripe size="small" :max-height="400" class="compact-table">
              <el-table-column label="代码" width="80">
                <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
              </el-table-column>
              <el-table-column prop="name" label="名称" width="90" />
              <el-table-column label="成交价" width="80">
                <template #default="{ row }">{{ row.trade_price?.toFixed(2) }}</template>
              </el-table-column>
              <el-table-column label="收盘价" width="80">
                <template #default="{ row }">{{ row.close_price != null ? row.close_price.toFixed(2) : '-' }}</template>
              </el-table-column>
              <el-table-column label="溢价率%" width="90">
                <template #default="{ row }">
                  <span v-if="row.premium_rate != null" :class="row.premium_rate >= 0 ? 'up' : 'down'">{{ row.premium_rate.toFixed(2) }}%</span>
                  <span v-else>-</span>
                </template>
              </el-table-column>
              <el-table-column label="成交量(万)" width="100">
                <template #default="{ row }">{{ row.trade_volume?.toFixed(2) }}</template>
              </el-table-column>
              <el-table-column label="成交额(亿)" width="100">
                <template #default="{ row }">{{ row.trade_amount?.toFixed(2) }}</template>
              </el-table-column>
              <el-table-column prop="buyer" label="买方" min-width="120" show-overflow-tooltip />
              <el-table-column prop="seller" label="卖方" min-width="120" show-overflow-tooltip />
            </el-table>
          </template>
        </template>
      </el-tab-pane>

      <!-- ==================== 每日报告 ==================== -->
      <el-tab-pane label="📰 每日报告" name="reports">
        <div class="search-bar">
          <el-button type="primary" @click="genReport" :loading="generating">生成今日报告</el-button>
        </div>
        <template v-if="reportDetail">
          <div class="report-header">
            <h2>{{ reportDetail.title }}</h2>
            <div class="report-meta"><span>{{ reportDetail.generated_at }}</span></div>
          </div>

          <div class="report-section" v-if="reportDetail.index_quotes?.length">
            <h3>📈 大盘指数</h3>
            <div class="index-report-cards">
              <div v-for="idx in reportDetail.index_quotes" :key="idx.code" class="ir-card" :class="idx.change_pct >= 0 ? 'up' : 'down'">
                <div class="ir-name">{{ idx.name }}</div>
                <div class="ir-price">{{ idx.close_price?.toFixed(2) }}</div>
                <div class="ir-change">{{ idx.change_pct >= 0 ? '+' : '' }}{{ idx.change_pct?.toFixed(2) }}%</div>
              </div>
            </div>
          </div>

          <div class="report-section">
            <h3>📊 市场情绪</h3>
            <div class="sentiment-card" :style="{borderLeftColor: reportDetail.market.sentiment_color}">
              <div class="sentiment-main">
                <span class="sentiment-icon">{{ reportDetail.market.sentiment_icon }}</span>
                <span class="sentiment-text" :style="{color: reportDetail.market.sentiment_color}">{{ reportDetail.market.sentiment }}</span>
              </div>
              <div class="sentiment-stats">
                <div class="ss-item"><span class="ss-label">上涨</span><span class="ss-val up">{{ reportDetail.market.up_count }}</span></div>
                <div class="ss-item"><span class="ss-label">下跌</span><span class="ss-val down">{{ reportDetail.market.down_count }}</span></div>
                <div class="ss-item"><span class="ss-label">平盘</span><span class="ss-val flat">{{ reportDetail.market.flat_count }}</span></div>
                <div class="ss-item"><span class="ss-label">涨停</span><span class="ss-val up">{{ reportDetail.market.limit_up_count }}</span></div>
                <div class="ss-item"><span class="ss-label">跌停</span><span class="ss-val down">{{ reportDetail.market.limit_down_count }}</span></div>
                <div class="ss-item"><span class="ss-label">上涨占比</span><span class="ss-val">{{ reportDetail.market.up_ratio }}%</span></div>
                <div class="ss-item"><span class="ss-label">平均涨幅</span><span class="ss-val" :class="reportDetail.market.avg_change >= 0 ? 'up' : 'down'">{{ reportDetail.market.avg_change >= 0 ? '+' : '' }}{{ reportDetail.market.avg_change?.toFixed(2) }}%</span></div>
              </div>
            </div>
          </div>

          <div class="report-section" v-if="reportDetail.sentiment?.has_data">
            <h3>🌡️ 恐贪指数</h3>
            <div class="fear-greed-display">
              <div class="fg-value" :style="{color: reportDetail.sentiment.sentiment_color}">{{ reportDetail.sentiment.fear_greed_index }}</div>
              <div class="fg-label" :style="{color: reportDetail.sentiment.sentiment_color}">{{ reportDetail.sentiment.sentiment_label }}</div>
              <div class="fg-bar-bg">
                <div class="fg-bar" :style="{width: reportDetail.sentiment.fear_greed_index + '%', background: reportDetail.sentiment.sentiment_color}"></div>
              </div>
            </div>
          </div>

          <div class="report-section">
            <h3>🚀 涨停复盘</h3>
            <div class="limit-up-summary">
              <div class="lus-item"><span class="lus-val up">{{ reportDetail.limit_up.count }}</span><span class="lus-label">涨停</span></div>
              <div class="lus-item"><span class="lus-val down">{{ reportDetail.limit_up.broken_count }}</span><span class="lus-label">炸板</span></div>
              <div class="lus-item"><span class="lus-val">{{ reportDetail.limit_up.seal_ratio }}%</span><span class="lus-label">封板率</span></div>
            </div>
            <template v-if="Object.keys(reportDetail.limit_up.board_ladder || {}).length">
              <h4 style="margin: 12px 0 8px; color: #606266">连板梯队</h4>
              <div class="board-ladder">
                <div v-for="(stocks, days) in reportDetail.limit_up.board_ladder" :key="days" class="ladder-row">
                  <span class="ladder-days">{{ days }}连板</span>
                  <span class="ladder-names">
                    <el-tag v-for="s in stocks" :key="s.code" size="small" type="danger" class="ladder-tag">{{ s.name }}<small v-if="s.industry"> · {{ s.industry }}</small></el-tag>
                  </span>
                </div>
              </div>
            </template>
            <template v-if="reportDetail.limit_up.industry_hot?.length">
              <h4 style="margin: 12px 0 8px; color: #606266">行业热点</h4>
              <div class="industry-hot">
                <div v-for="item in reportDetail.limit_up.industry_hot" :key="item.name" class="hot-item">
                  <span class="hot-name">{{ item.name }}</span>
                  <div class="hot-bar-bg"><div class="hot-bar" :style="{width: Math.min(item.count / (reportDetail.limit_up.industry_hot[0]?.count || 1) * 100, 100) + '%'}"></div></div>
                  <span class="hot-count">{{ item.count }}只</span>
                </div>
              </div>
            </template>
            <h4 style="margin: 12px 0 8px; color: #606266">涨停股票</h4>
            <el-table :data="reportDetail.limit_up.list" stripe size="small" :max-height="350" class="compact-table">
              <el-table-column prop="code" label="代码" width="80" />
              <el-table-column prop="name" label="名称" width="90" />
              <el-table-column label="涨幅%" width="75">
                <template #default="{ row }"><span class="up">{{ row.close_change?.toFixed(2) }}%</span></template>
              </el-table-column>
              <el-table-column prop="limit_type" label="类型" width="75" />
              <el-table-column prop="board_info" label="连板" width="60" />
              <el-table-column prop="first_time" label="首封" width="75" />
              <el-table-column label="封单额" width="85">
                <template #default="{ row }">{{ row.seal_amount != null ? row.seal_amount.toFixed(1) + '亿' : '-' }}</template>
              </el-table-column>
              <el-table-column prop="industry" label="行业" width="90" show-overflow-tooltip />
            </el-table>
          </div>

          <div class="report-section" v-if="reportDetail.dragon_tiger?.count > 0">
            <h3>🐉 龙虎榜</h3>
            <div class="nb-summary">
              <div class="nb-item"><span class="nb-label">上榜个股</span><span class="nb-val">{{ reportDetail.dragon_tiger.count }}</span></div>
              <div class="nb-item"><span class="nb-label">净买入</span><span class="nb-val" :class="reportDetail.dragon_tiger.total_net_buy >= 0 ? 'up' : 'down'">{{ fmtNum2(reportDetail.dragon_tiger.total_net_buy) }}亿</span></div>
            </div>
            <el-table :data="reportDetail.dragon_tiger.top_list" stripe size="small" :max-height="300" class="compact-table">
              <el-table-column prop="code" label="代码" width="80" />
              <el-table-column prop="name" label="名称" width="90" />
              <el-table-column label="净买入(亿)" width="100">
                <template #default="{ row }"><span :class="row.net_buy >= 0 ? 'up' : 'down'">{{ row.net_buy?.toFixed(2) }}</span></template>
              </el-table-column>
              <el-table-column prop="reason" label="上榜原因" min-width="120" show-overflow-tooltip />
            </el-table>
          </div>

          <template v-if="reportDetail.limit_down.count > 0">
            <div class="report-section">
              <h3>📉 跌停股票（{{ reportDetail.limit_down.count }}只）</h3>
              <el-table :data="reportDetail.limit_down.list" stripe size="small" :max-height="250" class="compact-table">
                <el-table-column prop="code" label="代码" width="80" />
                <el-table-column prop="name" label="名称" width="90" />
                <el-table-column label="跌幅%" width="75">
                  <template #default="{ row }"><span class="down">{{ row.close_change?.toFixed(2) }}%</span></template>
                </el-table-column>
                <el-table-column prop="industry" label="行业" width="100" show-overflow-tooltip />
              </el-table>
            </div>
          </template>

          <div class="report-section" v-if="reportDetail.sector.top_industries?.length || reportDetail.sector.top_concepts?.length">
            <h3>📊 板块涨跌</h3>
            <div class="sector-grid">
              <div class="sector-col" v-if="reportDetail.sector.top_industries?.length">
                <h4>行业涨幅 TOP10</h4>
                <div v-for="(s, i) in reportDetail.sector.top_industries" :key="s.name" class="sector-item">
                  <span class="sector-rank">{{ i + 1 }}</span>
                  <span class="sector-name">{{ s.name }}</span>
                  <span class="sector-change up">{{ s.avg_change >= 0 ? '+' : '' }}{{ s.avg_change?.toFixed(2) }}%</span>
                </div>
              </div>
              <div class="sector-col" v-if="reportDetail.sector.top_concepts?.length">
                <h4>概念涨幅 TOP10</h4>
                <div v-for="(s, i) in reportDetail.sector.top_concepts" :key="s.name" class="sector-item">
                  <span class="sector-rank">{{ i + 1 }}</span>
                  <span class="sector-name">{{ s.name }}</span>
                  <span class="sector-change up">{{ s.avg_change >= 0 ? '+' : '' }}{{ s.avg_change?.toFixed(2) }}%</span>
                </div>
              </div>
            </div>
          </div>

          <div class="report-section" v-if="reportDetail.capital.industry_top?.length">
            <h3>💰 资金流向</h3>
            <div class="capital-summary">
              <div class="cs-item"><span class="cs-label">总流入</span><span class="cs-val up">{{ fmtNum2(reportDetail.capital.total_inflow) }}亿</span></div>
              <div class="cs-item"><span class="cs-label">总流出</span><span class="cs-val down">{{ fmtNum2(reportDetail.capital.total_outflow) }}亿</span></div>
              <div class="cs-item"><span class="cs-label">净流入</span><span class="cs-val" :class="reportDetail.capital.net_inflow >= 0 ? 'up' : 'down'">{{ reportDetail.capital.net_inflow >= 0 ? '+' : '' }}{{ fmtNum2(reportDetail.capital.net_inflow) }}亿</span></div>
            </div>
            <div class="sector-grid">
              <div class="sector-col" v-if="reportDetail.capital.industry_top?.length">
                <h4>行业资金 TOP10</h4>
                <div v-for="(s, i) in reportDetail.capital.industry_top" :key="s.name" class="sector-item">
                  <span class="sector-rank">{{ i + 1 }}</span>
                  <span class="sector-name">{{ s.name }}</span>
                  <span class="sector-change" :class="s.net_inflow >= 0 ? 'up' : 'down'">{{ s.net_inflow >= 0 ? '+' : '' }}{{ s.net_inflow?.toFixed(1) }}亿</span>
                </div>
              </div>
              <div class="sector-col" v-if="reportDetail.capital.concept_top?.length">
                <h4>概念资金 TOP10</h4>
                <div v-for="(s, i) in reportDetail.capital.concept_top" :key="s.name" class="sector-item">
                  <span class="sector-rank">{{ i + 1 }}</span>
                  <span class="sector-name">{{ s.name }}</span>
                  <span class="sector-change" :class="s.net_inflow >= 0 ? 'up' : 'down'">{{ s.net_inflow >= 0 ? '+' : '' }}{{ s.net_inflow?.toFixed(1) }}亿</span>
                </div>
              </div>
            </div>
          </div>
        </template>
        <template v-else>
          <el-table :data="reportList" stripe size="small" class="compact-table" @row-click="showReport" style="cursor: pointer">
            <el-table-column prop="trade_date" label="日期" width="120" />
            <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
            <el-table-column prop="limit_up_count" label="涨停" width="70" />
            <el-table-column prop="avg_change" label="平均涨幅" width="100">
              <template #default="{ row }">{{ row.avg_change != null ? (row.avg_change >= 0 ? '+' : '') + row.avg_change?.toFixed(2) + '%' : '-' }}</template>
            </el-table-column>
          </el-table>
          <div class="empty-tip" v-if="!reportList.length">暂无报告，点击上方按钮生成</div>
        </template>
        <el-button v-if="reportDetail" text style="margin-top: 12px" @click="reportDetail = null">← 返回报告列表</el-button>
      </el-tab-pane>

      <!-- ==================== 自选股 ==================== -->
      <el-tab-pane label="⭐ 自选股" name="watchlist">
        <div class="search-bar">
          <el-input v-model="wlForm.code" placeholder="股票代码" style="width: 120px" />
          <el-button type="primary" @click="addWatchlist">添加</el-button>
          <el-button @click="checkAlerts">检查预警</el-button>
        </div>
        <el-table :data="watchlistData" stripe size="small" class="compact-table">
          <el-table-column label="代码" width="80">
            <template #default="{ row }"><a class="stock-link" @click="showKline(row.code, row.name)">{{ row.code }}</a></template>
          </el-table-column>
          <el-table-column prop="name" label="名称" width="80" />
          <el-table-column label="最新价" width="72">
            <template #default="{ row }">{{ row.close_price != null ? parseFloat(row.close_price).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="涨跌幅%" width="78">
            <template #default="{ row }"><span :style="changeStyle(row.close_change)">{{ fmtChangeVal(row.close_change) }}</span></template>
          </el-table-column>
          <el-table-column label="今开" width="65">
            <template #default="{ row }">{{ row.open_price != null ? parseFloat(row.open_price).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="最高" width="65">
            <template #default="{ row }">{{ row.high_price != null ? parseFloat(row.high_price).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="最低" width="65">
            <template #default="{ row }">{{ row.low_price != null ? parseFloat(row.low_price).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="昨收" width="65">
            <template #default="{ row }">{{ row.pre_close != null ? parseFloat(row.pre_close).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="成交额(亿)" width="88">
            <template #default="{ row }">{{ row.amount != null ? parseFloat(row.amount).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="成交量(万)" width="88">
            <template #default="{ row }">{{ row.volume != null ? parseFloat(row.volume).toFixed(2) : '-' }}</template>
          </el-table-column>
          <el-table-column label="最大涨幅%" width="82">
            <template #default="{ row }"><span class="up">{{ row.max_gain != null ? parseFloat(row.max_gain).toFixed(2) : '-' }}</span></template>
          </el-table-column>
          <el-table-column label="最大跌幅%" width="82">
            <template #default="{ row }"><span class="down">{{ row.max_loss != null ? parseFloat(row.max_loss).toFixed(2) : '-' }}</span></template>
          </el-table-column>
          <el-table-column label="备注" min-width="100">
            <template #default="{ row }">
              <div class="notes-cell" @click="editNotes(row)">
                <span v-if="row.notes">{{ row.notes }}</span>
                <span v-else class="notes-placeholder">点击添加</span>
                <el-icon :size="12" style="margin-left: 4px; flex-shrink: 0"><Edit /></el-icon>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="60" fixed="right">
            <template #default="{ row }">
              <el-button type="danger" size="small" link @click="removeWatchlist(row.code)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <h3 style="margin: 16px 0 8px">预警日志</h3>
        <el-table :data="alertLogs" stripe size="small" class="compact-table" :max-height="300">
          <el-table-column prop="code" label="代码" width="80" />
          <el-table-column prop="name" label="名称" width="90" />
          <el-table-column prop="alert_type" label="预警类型" width="100" />
          <el-table-column prop="alert_value" label="预警阈值" width="90" />
          <el-table-column prop="current_value" label="当前值" width="90" />
          <el-table-column prop="trade_date" label="日期" width="110" />
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- K线图弹窗 -->
    <el-dialog v-model="klineVisible" :title="`${klineCode} ${klineName} K线图`" width="900px" top="5vh"
               :close-on-click-modal="true" destroy-on-close>
      <div class="kline-header">
        <el-radio-group v-model="klinePeriod" size="small" @change="loadKline">
          <el-radio-button value="daily">日K</el-radio-button>
          <el-radio-button value="weekly">周K</el-radio-button>
          <el-radio-button value="monthly">月K</el-radio-button>
        </el-radio-group>
        <div class="kline-info" v-if="klineData?.kline?.length">
          <span>共 {{ klineData.kline.length }} 条数据</span>
          <span v-if="klineData.kline.length > 0">
            最新: <span :class="klineData.kline[klineData.kline.length-1]?.change_pct >= 0 ? 'up' : 'down'">
              {{ klineData.kline[klineData.kline.length-1]?.close }}
            </span>
          </span>
        </div>
      </div>
      <div v-if="klineLoading" style="text-align: center; padding: 60px 0">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <div style="margin-top: 8px; color: #909399">加载K线数据中...</div>
      </div>
      <v-chart v-else-if="klineChartOption" :option="klineChartOption" autoresize style="height: 500px" />
      <div v-else class="empty-tip">暂无K线数据</div>
    </el-dialog>

    <!-- 个股三维体检弹窗 -->
    <el-dialog v-model="diagnosisVisible" :title="`🏥 ${diagnosisCode} ${diagnosisName} 三维体检`" width="850px" top="5vh"
               :close-on-click-modal="true" destroy-on-close>
      <div v-if="diagnosisLoading" style="text-align: center; padding: 60px 0">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <div style="margin-top: 8px; color: #909399">加载体检数据中...</div>
      </div>
      <template v-else-if="diagnosisData?.has_data">
        <!-- 基本面速览 -->
        <div class="diag-section">
          <h4>📋 基本面速览</h4>
          <div class="diag-info-grid">
            <div class="diag-info-item"><span class="di-label">行业</span><span class="di-val">{{ diagnosisData.industry || '-' }}</span></div>
            <div class="diag-info-item"><span class="di-label">市盈率(动)</span><span class="di-val">{{ diagnosisData.pe || '-' }}</span></div>
            <div class="diag-info-item"><span class="di-label">市净率</span><span class="di-val">{{ diagnosisData.pb || '-' }}</span></div>
            <div class="diag-info-item"><span class="di-label">总市值</span><span class="di-val">{{ diagnosisData.total_mv || '-' }}</span></div>
            <div class="diag-info-item"><span class="di-label">流通市值</span><span class="di-val">{{ diagnosisData.float_mv || '-' }}</span></div>
          </div>
        </div>

        <!-- 核心题材标签 -->
        <div class="diag-section" v-if="diagnosisData.concepts?.length">
          <h4>🏷️ 核心题材</h4>
          <div class="concept-tags">
            <el-tag v-for="c in diagnosisData.concepts" :key="c" size="small" effect="plain" class="concept-tag">{{ c }}</el-tag>
          </div>
        </div>

        <!-- 个股资金流向 -->
        <div class="diag-section" v-if="fundFlowData?.has_data">
          <h4>💰 近期资金流向</h4>
          <v-chart :option="fundFlowChartOption" autoresize style="height: 280px" />
        </div>

        <!-- 详细信息 -->
        <div class="diag-section" v-if="diagnosisData.info && Object.keys(diagnosisData.info).length">
          <h4>📊 详细信息</h4>
          <div class="diag-detail-grid">
            <div v-for="(val, key) in diagnosisData.info" :key="key" class="diag-detail-item">
              <span class="dd-key">{{ key }}</span>
              <span class="dd-val">{{ val }}</span>
            </div>
          </div>
        </div>
      </template>
      <div v-else class="empty-tip">暂无体检数据</div>
    </el-dialog>

    <!-- 龙虎榜个股统计弹窗 -->
    <el-dialog v-model="lhbStatVisible" :title="`🐉 ${lhbStatCode} ${lhbStatName} 龙虎榜统计`" width="750px" top="8vh"
               :close-on-click-modal="true" destroy-on-close>
      <div v-if="lhbStatLoading" style="text-align: center; padding: 40px 0">
        <el-icon class="is-loading" :size="32"><Loading /></el-icon>
        <div style="margin-top: 8px; color: #909399">加载统计数据中...</div>
      </div>
      <template v-else-if="lhbStatData?.has_data">
        <el-table :data="lhbStatData.list || []" stripe size="small" :max-height="500" class="compact-table">
          <el-table-column prop="date" label="日期" width="110" />
          <el-table-column prop="reason" label="上榜原因" min-width="120" show-overflow-tooltip />
          <el-table-column label="买入(亿)" width="90">
            <template #default="{ row }"><span class="up">{{ row.buy_amount?.toFixed(2) }}</span></template>
          </el-table-column>
          <el-table-column label="卖出(亿)" width="90">
            <template #default="{ row }"><span class="down">{{ row.sell_amount?.toFixed(2) }}</span></template>
          </el-table-column>
          <el-table-column label="净买(亿)" width="90">
            <template #default="{ row }"><span :class="row.net_buy >= 0 ? 'up' : 'down'">{{ row.net_buy?.toFixed(2) }}</span></template>
          </el-table-column>
        </el-table>
      </template>
      <div v-else class="empty-tip">暂无龙虎榜统计数据</div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, shallowRef } from 'vue'
import { use } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'
import { PieChart, BarChart, LineChart, GaugeChart, CandlestickChart, TreemapChart } from 'echarts/charts'
import { TooltipComponent, GridComponent, LegendComponent, DataZoomComponent, VisualMapComponent } from 'echarts/components'
import VChart from 'vue-echarts'
import request from '../utils/request'
import dayjs from 'dayjs'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Loading, Edit } from '@element-plus/icons-vue'

use([CanvasRenderer, PieChart, BarChart, LineChart, GaugeChart, CandlestickChart, TreemapChart, TooltipComponent, GridComponent, LegendComponent, DataZoomComponent, VisualMapComponent])

const activeTab = ref('dashboard')
const currentDate = ref(dayjs().format('YYYY-MM-DD'))
const overview = shallowRef(null)
const sectorData = shallowRef(null)
const limitUpData = shallowRef(null)
const capitalData = shallowRef(null)
const indexQuotes = shallowRef([])
const sentimentData = shallowRef(null)
const dragonTigerData = shallowRef(null)
const marginData = shallowRef(null)
const strongPoolData = shallowRef(null)
const blockTradeData = shallowRef(null)
const searchResults = ref([])
const searchKeyword = ref('')
const searchSortBy = ref('close_change')
const searchSortOrder = ref('desc')
const reportList = ref([])
const reportDetail = shallowRef(null)
const generating = ref(false)
const watchlistData = ref([])
const alertLogs = ref([])
const selectedLhb = shallowRef(null)
const wlForm = ref({ code: '' })

const klineVisible = ref(false)
const klineCode = ref('')
const klineName = ref('')
const klinePeriod = ref('daily')
const klineData = shallowRef(null)
const klineLoading = ref(false)

const intradayData = shallowRef(null)
const intradayLoading = ref(false)
const intradayFilter = ref('')

const prevLimitUpData = shallowRef(null)

const heatmapType = ref('industry')
const heatmapSizeBy = ref('change_pct')
const heatmapData = shallowRef(null)

const diagnosisVisible = ref(false)
const diagnosisCode = ref('')
const diagnosisName = ref('')
const diagnosisData = shallowRef(null)
const diagnosisLoading = ref(false)
const fundFlowData = shallowRef(null)

const lhbStatVisible = ref(false)
const lhbStatCode = ref('')
const lhbStatName = ref('')
const lhbStatData = shallowRef(null)
const lhbStatLoading = ref(false)

const showKline = (code, name) => {
  klineCode.value = code
  klineName.value = name || ''
  klinePeriod.value = 'daily'
  klineVisible.value = true
  loadKline()
}

const loadKline = async () => {
  klineLoading.value = true
  klineData.value = null
  try {
    const res = await request.get('/api/stock/kline', {
      params: { code: klineCode.value, period: klinePeriod.value, limit: 120 }
    })
    klineData.value = res
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
  klineLoading.value = false
}

const showDiagnosis = (code, name) => {
  diagnosisCode.value = code
  diagnosisName.value = name || ''
  diagnosisVisible.value = true
  diagnosisLoading.value = true
  diagnosisData.value = null
  fundFlowData.value = null

  Promise.all([
    request.get('/api/stock/stock-diagnosis', { params: { code } }),
    request.get('/api/stock/individual-fund-flow', { params: { code } }),
  ]).then(([diag, flow]) => {
    diagnosisData.value = diag
    fundFlowData.value = flow
    diagnosisLoading.value = false
  }).catch(e => {
diagnosisLoading.value = false
  })
}

const showLhbStatistic = (code, name) => {
  lhbStatCode.value = code
  lhbStatName.value = name || ''
  lhbStatVisible.value = true
  lhbStatLoading.value = true
  lhbStatData.value = null

  request.get('/api/stock/dragon-tiger-statistic', { params: { symbol: code } })
    .then(res => { lhbStatData.value = res; lhbStatLoading.value = false })
    .catch(e => {
lhbStatLoading.value = false })
}

const klineChartOption = computed(() => {
  if (!klineData.value?.kline?.length) return null
  const data = klineData.value.kline
  const dates = data.map(d => d.date)
  const ohlc = data.map(d => [d.open, d.close, d.low, d.high])
  const volumes = data.map(d => d.volume)
  const changes = data.map(d => d.change_pct)

  const calcMA = (dayCount) => {
    const result = []
    for (let i = 0; i < data.length; i++) {
      if (i < dayCount - 1) { result.push(null); continue }
      let sum = 0
      for (let j = 0; j < dayCount; j++) sum += (data[i - j]?.close || 0)
      result.push(parseFloat((sum / dayCount).toFixed(2)))
    }
    return result
  }

  return {
    animation: false,
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'cross' },
      formatter: (params) => {
        if (!params || !params.length) return ''
        const idx = params[0].dataIndex
        const d = data[idx]
        if (!d) return ''
        const color = d.change_pct >= 0 ? '#f56c6c' : '#67c23a'
        return `<div style="font-size:12px">
          <div style="font-weight:700;margin-bottom:4px">${d.date}</div>
          <div>开盘: ${d.open} 收盘: <span style="color:${color};font-weight:700">${d.close}</span></div>
          <div>最高: ${d.high} 最低: ${d.low}</div>
          <div>涨跌幅: <span style="color:${color};font-weight:700">${d.change_pct?.toFixed(2)}%</span></div>
          <div>成交量: ${d.volume} 成交额: ${d.amount}</div>
          <div>换手率: ${d.turnover_rate?.toFixed(2)}%</div>
        </div>`
      }
    },
    legend: { data: ['K线', 'MA5', 'MA10', 'MA20'], top: 0 },
    grid: [
      { left: 80, right: 30, top: 40, height: '55%' },
      { left: 80, right: 30, top: '72%', height: '18%' },
    ],
    xAxis: [
      { type: 'category', data: dates, gridIndex: 0, axisLabel: { fontSize: 10 }, boundaryGap: true, axisTick: { show: false } },
      { type: 'category', data: dates, gridIndex: 1, axisLabel: { show: false }, boundaryGap: true, axisTick: { show: false } },
    ],
    yAxis: [
      { type: 'value', gridIndex: 0, scale: true, splitLine: { lineStyle: { color: '#f0f0f0' } } },
      { type: 'value', gridIndex: 1, scale: true, splitLine: { show: false }, axisLabel: { show: false } },
    ],
    dataZoom: [
      { type: 'inside', xAxisIndex: [0, 1], start: 50, end: 100 },
      { type: 'slider', xAxisIndex: [0, 1], start: 50, end: 100, height: 20, bottom: 5 },
    ],
    series: [
      {
        name: 'K线', type: 'candlestick', data: ohlc, xAxisIndex: 0, yAxisIndex: 0,
        itemStyle: {
          color: '#f56c6c', color0: '#67c23a',
          borderColor: '#f56c6c', borderColor0: '#67c23a',
        },
      },
      {
        name: 'MA5', type: 'line', data: calcMA(5), xAxisIndex: 0, yAxisIndex: 0,
        smooth: true, lineStyle: { width: 1 }, symbol: 'none',
        itemStyle: { color: '#e6a23c' },
      },
      {
        name: 'MA10', type: 'line', data: calcMA(10), xAxisIndex: 0, yAxisIndex: 0,
        smooth: true, lineStyle: { width: 1 }, symbol: 'none',
        itemStyle: { color: '#409eff' },
      },
      {
        name: 'MA20', type: 'line', data: calcMA(20), xAxisIndex: 0, yAxisIndex: 0,
        smooth: true, lineStyle: { width: 1 }, symbol: 'none',
        itemStyle: { color: '#909399' },
      },
      {
        name: '成交量', type: 'bar', data: volumes.map((v, i) => ({
          value: v,
          itemStyle: { color: (changes[i] || 0) >= 0 ? 'rgba(245,108,108,0.6)' : 'rgba(103,194,58,0.6)' }
        })), xAxisIndex: 1, yAxisIndex: 1,
      },
    ],
  }
})

const fundFlowChartOption = computed(() => {
  if (!fundFlowData.value?.list?.length) return null
  const data = [...fundFlowData.value.list].reverse()
  const dates = data.map(d => d.date?.slice(5) || '')

  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['超大单', '大单', '中单', '小单'], top: 0 },
    grid: { left: 60, right: 20, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: dates, axisLabel: { fontSize: 10 } },
    yAxis: { type: 'value', name: '万元' },
    series: [
      { name: '超大单', type: 'bar', stack: 'flow', data: data.map(d => d.super_large_net || 0), itemStyle: { color: '#f56c6c' } },
      { name: '大单', type: 'bar', stack: 'flow', data: data.map(d => d.large_net || 0), itemStyle: { color: '#e6a23c' } },
      { name: '中单', type: 'bar', stack: 'flow', data: data.map(d => d.medium_net || 0), itemStyle: { color: '#409eff' } },
      { name: '小单', type: 'bar', stack: 'flow', data: data.map(d => d.small_net || 0), itemStyle: { color: '#67c23a' } },
    ],
  }
})

const changeStyle = (val) => {
  if (val == null) return { color: '#909399' }
  const n = parseFloat(val)
  return { color: n > 0 ? '#f56c6c' : n < 0 ? '#67c23a' : '#909399', fontWeight: n !== 0 ? '600' : 'normal' }
}
const fmtChangeVal = (val) => {
  if (val == null) return '-'
  return parseFloat(val).toFixed(2) + '%'
}
const fmtNum2 = (val) => val != null ? parseFloat(val).toFixed(2) : '0.00'

const intradayTagType = (type) => {
  if (!type) return 'info'
  if (type.includes('买入') || type.includes('拉升') || type.includes('反弹') || type.includes('上涨') || type.includes('涨停')) return 'danger'
  if (type.includes('卖出') || type.includes('打压') || type.includes('下跌') || type.includes('跳水') || type.includes('跌停')) return 'success'
  return 'warning'
}

const filteredIntradayList = computed(() => {
  if (!intradayData.value?.list) return []
  if (!intradayFilter.value) return intradayData.value.list
  return intradayData.value.list.filter(i => i.change_type?.includes(intradayFilter.value))
})

const boardLadder = computed(() => {
  if (!limitUpData.value?.limit_up_list) return null
  const ladder = {}
  for (const s of limitUpData.value.limit_up_list) {
    const days = s.consecutive_days || 1
    const key = `${days}`
    if (!ladder[key]) ladder[key] = []
    ladder[key].push({ code: s.code, name: s.name, industry: s.industry })
  }
  const sortedKeys = Object.keys(ladder).sort((a, b) => parseInt(b) - parseInt(a))
  const sorted = {}
  for (const k of sortedKeys) sorted[k] = ladder[k]
  return sorted
})

const treemapOption = computed(() => {
  const items = heatmapData.value?.[heatmapType.value]
  if (!items?.length) return null

  const sizeBy = heatmapSizeBy.value
  const treemapData = items.map(item => {
    const val = sizeBy === 'net_inflow' ? Math.abs(item.net_inflow || 0) : Math.abs(item.change_pct || 0)
    return {
      name: item.name,
      value: Math.max(val, 0.01),
      change_pct: item.change_pct || 0,
      net_inflow: item.net_inflow || 0,
      stock_count: item.stock_count || 0,
      up_count: item.up_count || 0,
      down_count: item.down_count || 0,
    }
  })

  return {
    tooltip: {
      formatter: (info) => {
        const d = info.data
        return `<div style="font-size:13px">
          <div style="font-weight:700;margin-bottom:4px">${d.name}</div>
          <div>涨跌幅: <span style="color:${d.change_pct >= 0 ? '#f56c6c' : '#67c23a'};font-weight:700">${d.change_pct >= 0 ? '+' : ''}${d.change_pct?.toFixed(2)}%</span></div>
          <div>净流入: <span style="color:${d.net_inflow >= 0 ? '#f56c6c' : '#67c23a'};font-weight:700">${d.net_inflow >= 0 ? '+' : ''}${d.net_inflow?.toFixed(2)}亿</span></div>
          <div>股票数: ${d.stock_count} | 上涨: ${d.up_count} | 下跌: ${d.down_count}</div>
        </div>`
      }
    },
    series: [{
      type: 'treemap',
      data: treemapData,
      roam: false,
      nodeClick: false,
      breadcrumb: { show: false },
      label: {
        show: true,
        formatter: (info) => {
          const d = info.data
          return `${d.name}\n${d.change_pct >= 0 ? '+' : ''}${d.change_pct?.toFixed(2)}%`
        },
        fontSize: 11,
        lineHeight: 16,
      },
      itemStyle: {
        borderColor: '#fff',
        borderWidth: 2,
        gapWidth: 2,
      },
      colorMappingBy: 'value',
      visualMin: -5,
      visualMax: 5,
      levels: [{
        itemStyle: {
          borderColor: '#fff',
          borderWidth: 2,
          gapWidth: 2,
        },
      }],
    }],
    visualMap: {
      type: 'continuous',
      min: -5,
      max: 5,
      inRange: {
        color: ['#2b8a3e', '#51cf66', '#ffe066', '#ff922b', '#f03e3e']
      },
      text: ['涨', '跌'],
      show: true,
      bottom: 10,
      left: 'center',
      itemWidth: 12,
      itemHeight: 100,
    },
  }
})

const pieOption = computed(() => {
  if (!overview.value) return {}
  const o = overview.value
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '70%'], itemStyle: { borderRadius: 8 },
      data: [
        { value: o.up_count, name: '上涨', itemStyle: { color: '#f56c6c' } },
        { value: o.down_count, name: '下跌', itemStyle: { color: '#67c23a' } },
        { value: o.flat_count, name: '平盘', itemStyle: { color: '#909399' } }
      ]
    }]
  }
})

const makeBarOption = (items) => {
  if (!items?.length) return {}
  const names = items.map(i => i.name)
  const vals = items.map(i => parseFloat((i.avg_change ?? 0).toFixed(2)))
  return {
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].name}<br/>平均涨幅: ${p[0].value}%` },
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [{ type: 'bar', data: vals.reverse(), itemStyle: { color: (p) => p.value >= 0 ? '#f56c6c' : '#67c23a', borderRadius: [0, 4, 4, 0] } }]
  }
}

const conceptTopOption = computed(() => makeBarOption(sectorData.value?.top_concepts?.slice(0, 10)))
const industryUpOption = computed(() => makeBarOption(sectorData.value?.top_industries?.slice(0, 10)))
const industryDownOption = computed(() => makeBarOption(sectorData.value?.bottom_industries?.slice(0, 10)))
const sectorIndustryUpOption = computed(() => makeBarOption(sectorData.value?.top_industries?.slice(0, 20)))
const sectorConceptUpOption = computed(() => makeBarOption(sectorData.value?.top_concepts?.slice(0, 20)))
const sectorIndustryDownOption = computed(() => makeBarOption(sectorData.value?.bottom_industries?.slice(0, 20)))
const sectorConceptDownOption = computed(() => makeBarOption(sectorData.value?.bottom_concepts?.slice(0, 20)))

const limitUpTypeOption = computed(() => {
  const dist = limitUpData.value?.limit_up_by_type
  if (!dist || !Object.keys(dist).length) return {}
  return {
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{ type: 'pie', radius: ['40%', '70%'], itemStyle: { borderRadius: 8 },
      data: Object.entries(dist).map(([name, value]) => ({ name, value }))
    }]
  }
})

const limitUpIndustryOption = computed(() => {
  const dist = limitUpData.value?.limit_up_by_industry
  if (!dist || !Object.keys(dist).length) return {}
  const items = Object.entries(dist).map(([name, value]) => ({ name, avg_change: value })).sort((a, b) => b.avg_change - a.avg_change).slice(0, 10)
  return makeBarOption(items)
})

const makeCapitalBarOption = (items) => {
  if (!items?.length) return {}
  const names = items.map(i => i.name)
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['流入', '流出', '净流入'] },
    grid: { left: 100, right: 30, top: 40, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [
      { name: '流入', type: 'bar', stack: 'flow', data: items.map(i => parseFloat((i.inflow || 0).toFixed(2))).reverse(), itemStyle: { color: '#f56c6c', borderRadius: [0, 2, 2, 0] } },
      { name: '流出', type: 'bar', stack: 'flow2', data: items.map(i => parseFloat((i.outflow || 0).toFixed(2))).reverse(), itemStyle: { color: '#67c23a', borderRadius: [0, 2, 2, 0] } },
      { name: '净流入', type: 'bar', data: items.map(i => parseFloat((i.net_inflow || 0).toFixed(2))).reverse(), itemStyle: { color: (p) => p.value >= 0 ? '#e6a23c' : '#409eff', borderRadius: [0, 4, 4, 0] } }
    ]
  }
}

const capitalIndustryOption = computed(() => makeCapitalBarOption(capitalData.value?.industry_flow?.slice(0, 20)))
const capitalConceptOption = computed(() => makeCapitalBarOption(capitalData.value?.concept_flow?.slice(0, 20)))

// ====== 融资融券图表 ======
const marginStructureOption = computed(() => {
  const d = marginData.value
  if (!d?.has_data) return null
  const rz = d.total_rz_balance || 0
  const rq = d.total_rq_balance || 0
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}亿 ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '70%'], itemStyle: { borderRadius: 8 },
      data: [
        { value: parseFloat(rz.toFixed(2)), name: '融资余额', itemStyle: { color: '#f56c6c' } },
        { value: parseFloat(rq.toFixed(2)), name: '融券余额', itemStyle: { color: '#67c23a' } },
      ]
    }]
  }
})

const marginFlowOption = computed(() => {
  const d = marginData.value
  if (!d?.has_data) return null
  return {
    tooltip: { trigger: 'axis' },
    legend: { data: ['融资买入', '融券卖出'], top: 0 },
    grid: { left: 80, right: 30, top: 40, bottom: 30 },
    xAxis: { type: 'category', data: ['当日'], axisLabel: { fontSize: 12 } },
    yAxis: { type: 'value', name: '亿元' },
    series: [
      { name: '融资买入', type: 'bar', data: [d.total_rz_buy || 0], itemStyle: { color: '#f56c6c', borderRadius: [4, 4, 0, 0] }, barWidth: 60, label: { show: true, position: 'top', formatter: '{c}亿' } },
      { name: '融券卖出', type: 'bar', data: [d.total_rq_sell || 0], itemStyle: { color: '#67c23a', borderRadius: [4, 4, 0, 0] }, barWidth: 60, label: { show: true, position: 'top', formatter: '{c}亿' } },
    ]
  }
})

const marginRzBuyOption = computed(() => {
  const items = marginData.value?.rz_buy_top
  if (!items?.length) return null
  const names = items.map(i => i.name)
  const vals = items.map(i => parseFloat((i.rz_buy || 0).toFixed(2)))
  return {
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].name}<br/>融资买入: ${p[0].value}亿` },
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [{ type: 'bar', data: vals.reverse(), itemStyle: { color: '#f56c6c', borderRadius: [0, 4, 4, 0] } }]
  }
})

const marginRqSellOption = computed(() => {
  const items = marginData.value?.rq_sell_top
  if (!items?.length) return null
  const names = items.map(i => i.name)
  const vals = items.map(i => parseFloat((i.rq_sell || 0).toFixed(2)))
  return {
    tooltip: { trigger: 'axis', formatter: (p) => `${p[0].name}<br/>融券卖出: ${p[0].value}亿` },
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [{ type: 'bar', data: vals.reverse(), itemStyle: { color: '#67c23a', borderRadius: [0, 4, 4, 0] } }]
  }
})

// ====== 大宗交易图表 ======
const blockTradePieOption = computed(() => {
  const d = blockTradeData.value
  if (!d?.has_data) return null
  const premium = d.premium_amount || 0
  const discount = d.discount_amount || 0
  const flat = d.flat_amount || (d.total_amount - premium - discount)
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}亿 ({d}%)' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '70%'], itemStyle: { borderRadius: 8 },
      data: [
        { value: parseFloat(premium.toFixed(2)), name: '溢价成交', itemStyle: { color: '#f56c6c' } },
        { value: parseFloat(discount.toFixed(2)), name: '折价成交', itemStyle: { color: '#67c23a' } },
        { value: parseFloat(Math.max(flat, 0).toFixed(2)), name: '平价成交', itemStyle: { color: '#909399' } },
      ].filter(d => d.value > 0)
    }]
  }
})

const blockTradeTopOption = computed(() => {
  const items = blockTradeData.value?.amount_top
  if (!items?.length) return null
  const names = items.map(i => i.name)
  const vals = items.map(i => parseFloat((i.trade_amount || 0).toFixed(2)))
  const colors = items.map(i => i.premium_rate == null ? '#409eff' : (i.premium_rate >= 0 ? '#f56c6c' : '#67c23a'))
  return {
    tooltip: { trigger: 'axis', formatter: (p) => {
      const idx = p[0].dataIndex
      const item = items[idx]
      const pr = item.premium_rate == null ? '未知' : `${item.premium_rate.toFixed(2)}%`
      return `${item.name}<br/>成交额: ${item.trade_amount?.toFixed(2)}亿<br/>溢价率: ${pr}`
    }},
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value' },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [{ type: 'bar', data: vals.reverse().map((v, i) => ({ value: v, itemStyle: { color: colors[colors.length - 1 - i], borderRadius: [0, 4, 4, 0] } })) }]
  }
})

// ====== 强势股池图表 ======
const strongPoolIndustryOption = computed(() => {
  const items = strongPoolData.value?.industry_dist
  if (!items?.length) return null
  return {
    tooltip: { trigger: 'item', formatter: '{b}: {c}只 ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },
    series: [{
      type: 'pie', radius: ['35%', '65%'], itemStyle: { borderRadius: 6 },
      label: { formatter: '{b}\n{c}只', fontSize: 11 },
      data: items.map(d => ({ value: d.value, name: d.name }))
    }]
  }
})

const strongPoolChangeTopOption = computed(() => {
  const items = strongPoolData.value?.change_top
  if (!items?.length) return null
  const names = items.map(i => i.name)
  const vals = items.map(i => parseFloat((i.close_change || 0).toFixed(2)))
  return {
    tooltip: { trigger: 'axis', formatter: (p) => {
      const idx = p[0].dataIndex
      const item = items[idx]
      return `${item.name} (${item.industry})<br/>涨幅: ${item.close_change?.toFixed(2)}%`
    }},
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value', axisLabel: { formatter: '{value}%' } },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [{ type: 'bar', data: vals.reverse().map(v => ({
      value: v,
      itemStyle: { color: v >= 9.9 ? '#f56c6c' : v >= 5 ? '#e6a23c' : '#67c23a', borderRadius: [0, 4, 4, 0] }
    })) }]
  }
})

const strongPoolAmountTopOption = computed(() => {
  const items = strongPoolData.value?.amount_top
  if (!items?.length) return null
  const names = items.map(i => i.name)
  const vals = items.map(i => parseFloat((i.amount || 0).toFixed(2)))
  return {
    tooltip: { trigger: 'axis', formatter: (p) => {
      const idx = p[0].dataIndex
      const item = items[idx]
      return `${item.name}<br/>成交额: ${item.amount?.toFixed(2)}亿<br/>涨幅: ${item.close_change?.toFixed(2)}%`
    }},
    grid: { left: 100, right: 30, top: 10, bottom: 30 },
    xAxis: { type: 'value', axisLabel: { formatter: '{value}亿' } },
    yAxis: { type: 'category', data: names.reverse(), axisLabel: { fontSize: 11 } },
    series: [{ type: 'bar', data: vals.reverse().map(v => ({
      value: v,
      itemStyle: { color: '#409eff', borderRadius: [0, 4, 4, 0] }
    })) }]
  }
})

const loadDashboard = async () => {
  try {
    const [o, s, idx, sent] = await Promise.all([
      request.get('/api/stock/overview', { params: { date: currentDate.value } }),
      request.get('/api/stock/sectors', { params: { date: currentDate.value, top_n: 20 } }),
      request.get('/api/stock/index-quotes', { params: { date: currentDate.value } }),
      request.get('/api/stock/market-sentiment', { params: { date: currentDate.value } }),
    ])
    overview.value = o
    sectorData.value = s
    indexQuotes.value = Array.isArray(idx) ? idx : []
    sentimentData.value = sent
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const doSearch = async () => {
  try {
    const res = await request.get('/api/stock/search', {
      params: { date: currentDate.value, keyword: searchKeyword.value, sort_by: searchSortBy.value, sort_order: searchSortOrder.value, limit: 500 }
    })
    searchResults.value = Array.isArray(res) ? res : (res?.stocks || res?.records || res?.data || [])
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadLimitUp = async () => {
  try {
    const [lu, prev] = await Promise.all([
      request.get('/api/stock/limit-up', { params: { date: currentDate.value } }),
      request.get('/api/stock/previous-limit-up', { params: { date: currentDate.value } }).catch(() => null),
    ])
    limitUpData.value = lu
    prevLimitUpData.value = prev
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadCapitalFlow = async () => {
  try {
    capitalData.value = await request.get('/api/stock/capital-flow', { params: { date: currentDate.value, top_n: 20 } })
  } catch (e) { capitalData.value = null }
}

const loadDragonTiger = async () => {
  try {
    dragonTigerData.value = await request.get('/api/stock/dragon-tiger', { params: { date: currentDate.value } })
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadMarginTrading = async () => {
  try {
    marginData.value = await request.get('/api/stock/margin-trading', { params: { date: currentDate.value, top_n: 20 } })
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadStrongPool = async () => {
  try {
    strongPoolData.value = await request.get('/api/stock/strong-pool', { params: { date: currentDate.value } })
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadBlockTrade = async () => {
  try {
    blockTradeData.value = await request.get('/api/stock/block-trade', { params: { date: currentDate.value } })
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadIntradayChanges = async () => {
  intradayLoading.value = true
  try {
    intradayData.value = await request.get('/api/stock/intraday-changes')
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
  intradayLoading.value = false
}

const loadSectorHeatmap = async () => {
  try {
    heatmapData.value = await request.get('/api/stock/sector-heatmap', { params: { date: currentDate.value } })
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadReports = async () => {
  try {
    const res = await request.get('/api/stock/reports/list', { params: { limit: 30 } })
    reportList.value = Array.isArray(res) ? res : (res?.records || [])
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const genReport = async () => {
  generating.value = true
  try {
    const res = await request.post('/api/stock/reports/generate', { date: currentDate.value, format: 'markdown' })
    reportDetail.value = res
    ElMessage.success('报告生成成功')
    await loadReports()
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
  generating.value = false
}

const showReport = async (row) => {
  try {
    reportDetail.value = await request.get('/api/stock/reports/detail', { params: { date: row.trade_date } })
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadWatchlist = async () => {
  try {
    const res = await request.get('/api/stock/watchlist/list', { params: { date: currentDate.value } })
    watchlistData.value = Array.isArray(res) ? res : (res?.records || [])
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const addWatchlist = async () => {
  if (!wlForm.value.code) return
  try {
    await request.post('/api/stock/watchlist/add', wlForm.value)
    ElMessage.success('添加成功')
    wlForm.value = { code: '' }
    await loadWatchlist()
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const removeWatchlist = async (code) => {
  try {
    await request.delete('/api/stock/watchlist/remove', { params: { code } })
    ElMessage.success('删除成功')
    await loadWatchlist()
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const editNotes = async (row) => {
  try {
    const { value } = await ElMessageBox.prompt('请输入备注', '编辑备注', {
      inputValue: row.notes || '',
      confirmButtonText: '保存',
      cancelButtonText: '取消',
      inputPlaceholder: '输入备注内容...',
    })
    if (value !== null) {
      await request.put('/api/stock/watchlist/update', { code: row.code, notes: value })
      row.notes = value
      ElMessage.success('备注已更新')
    }
  } catch (e) { /* 用户取消 */ }
}

const checkAlerts = async () => {
  try {
    await request.get('/api/stock/watchlist/alerts/check', { params: { date: currentDate.value } })
    const res = await request.get('/api/stock/watchlist/alerts/logs', { params: { limit: 50 } })
    alertLogs.value = Array.isArray(res) ? res : (res?.records || [])
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

const loadAlertLogs = async () => {
  try {
    const res = await request.get('/api/stock/watchlist/alerts/logs', { params: { limit: 50 } })
    alertLogs.value = Array.isArray(res) ? res : (res?.records || [])
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
}

watch(currentDate, () => {
  const tab = activeTab.value
  if (tab === 'dashboard') loadDashboard()
  else if (tab === 'sectorHeatmap') loadSectorHeatmap()
  else if (tab === 'limitUp') loadLimitUp()
  else if (tab === 'capitalFlow') loadCapitalFlow()
  else if (tab === 'search') doSearch()
  else if (tab === 'dragonTiger') loadDragonTiger()
  else if (tab === 'marginTrading') loadMarginTrading()
  else if (tab === 'strongPool') loadStrongPool()
  else if (tab === 'blockTrade') loadBlockTrade()
  else if (tab === 'intradayChanges') loadIntradayChanges()
})

watch(activeTab, (tab) => {
  if (tab === 'dashboard' && !overview.value) loadDashboard()
  else if (tab === 'limitUp' && !limitUpData.value) loadLimitUp()
  else if (tab === 'sectorHeatmap') { if (!sectorData.value) loadDashboard(); if (!heatmapData.value) loadSectorHeatmap() }
  else if (tab === 'capitalFlow' && !capitalData.value) loadCapitalFlow()
  else if (tab === 'search' && !searchResults.value.length) doSearch()
  else if (tab === 'dragonTiger' && !dragonTigerData.value) loadDragonTiger()
  else if (tab === 'marginTrading' && !marginData.value) loadMarginTrading()
  else if (tab === 'strongPool' && !strongPoolData.value) loadStrongPool()
  else if (tab === 'blockTrade' && !blockTradeData.value) loadBlockTrade()
  else if (tab === 'intradayChanges' && !intradayData.value) loadIntradayChanges()
  else if (tab === 'reports') { if (!reportList.value.length) loadReports(); if (!reportDetail.value) showReport({ trade_date: currentDate.value }) }
  else if (tab === 'watchlist' && !watchlistData.value.length) { loadWatchlist(); loadAlertLogs() }
})

onMounted(async () => {
  try {
    const dates = await request.get('/api/stock/dates')
    if (Array.isArray(dates) && dates.length > 0) {
      currentDate.value = dates[0]
    }
  } catch (e) {
  ElMessage.error(typeof e === 'string' ? e : (e.message || '操作失败'))
}
  loadDashboard()
})
</script>

<style scoped>
.stock-container { max-width: 1200px; margin: 0 auto; padding: 20px; }
.stock-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 20px; }
.stock-header h1 { font-size: 1.5rem; color: #5c4b4d; margin: 0; }
.header-right { display: flex; align-items: center; gap: 12px; }
.data-source-tag { font-size: 0.85rem; padding: 4px 10px; border-radius: 12px; background: #f0f9eb; color: #67c23a; }
.stock-tabs :deep(.el-tabs__header) { margin-bottom: 16px; }
.stock-tabs :deep(.el-tabs__nav-wrap) { overflow: visible !important; }
.stock-tabs :deep(.el-tabs__nav-scroll) { overflow: visible !important; }
.stock-tabs :deep(.el-tabs__nav) { display: flex !important; flex-wrap: wrap !important; border: none !important; }
.stock-tabs :deep(.el-tabs__item) { border: 1px solid #dcdfe6 !important; border-radius: 4px !important; margin: 2px 3px !important; padding: 0 12px !important; height: 32px !important; line-height: 32px !important; font-size: 0.82rem !important; }
.stock-tabs :deep(.el-tabs__item.is-active) { border-color: #409eff !important; background: #409eff !important; color: #fff !important; }
.stock-tabs :deep(.el-tabs__item:hover) { color: #409eff; }
.stock-tabs :deep(.el-tabs__item.is-active:hover) { color: #fff; }
.stock-tabs :deep(.el-tabs__active-bar) { display: none !important; }

.index-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; margin-bottom: 16px; }
.index-card { padding: 16px; border-radius: 12px; text-align: center; background: #f5f7fa; border: 1px solid #ebeef5; }
.index-card.up { background: #fef0f0; border-color: #fab6b6; }
.index-card.down { background: #f0f9eb; border-color: #b3e19d; }
.idx-name { font-size: 0.85rem; color: #909399; margin-bottom: 4px; }
.idx-price { font-size: 1.3rem; font-weight: 700; color: #303133; }
.idx-change { font-size: 0.9rem; font-weight: 600; margin-top: 2px; }
.index-card.up .idx-price, .index-card.up .idx-change { color: #f56c6c; }
.index-card.down .idx-price, .index-card.down .idx-change { color: #67c23a; }

.sentiment-gauge { margin-bottom: 16px; }
.gauge-card { background: #fff; border-radius: 12px; padding: 16px; border: 1px solid #ebeef5; }
.gauge-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.gauge-title { font-weight: 600; font-size: 0.95rem; }
.gauge-label { font-weight: 700; font-size: 1.1rem; }
.gauge-bar-bg { height: 16px; background: linear-gradient(90deg, #67c23a, #e6a23c, #f56c6c); border-radius: 8px; position: relative; opacity: 0.3; }
.gauge-bar { height: 100%; border-radius: 8px; position: absolute; top: 0; left: 0; opacity: 0.9; }
.gauge-labels { display: flex; justify-content: space-between; font-size: 0.75rem; color: #909399; margin-top: 4px; }
.gauge-stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-top: 12px; }
.gs-item { text-align: center; }
.gs-label { display: block; font-size: 0.75rem; color: #909399; }
.gs-val { font-size: 0.95rem; font-weight: 600; color: #303133; }

.sentiment-thermometer { margin-bottom: 16px; }
.thermo-card { background: #fff; border-radius: 12px; padding: 16px; border: 1px solid #ebeef5; }
.thermo-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.thermo-title { font-weight: 600; font-size: 0.95rem; }
.thermo-label { font-weight: 700; font-size: 1rem; }
.thermo-stats { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-bottom: 12px; }
.ts-item { text-align: center; }
.ts-label { display: block; font-size: 0.75rem; color: #909399; }
.ts-val { font-size: 1rem; font-weight: 700; }
.thermo-bar-wrap { margin-top: 8px; }
.thermo-bar-bg { height: 20px; background: #f5f5f5; border-radius: 10px; position: relative; overflow: hidden; }
.thermo-bar { height: 100%; border-radius: 10px; transition: width 0.5s ease; }
.thermo-scale { display: flex; justify-content: space-between; font-size: 0.7rem; color: #909399; margin-top: 4px; }

.board-ladder-section { margin-bottom: 16px; }
.board-ladder { display: flex; flex-direction: column; gap: 10px; }
.ladder-row { display: flex; align-items: flex-start; gap: 10px; padding: 8px 12px; border-radius: 8px; background: #fafafa; }
.ladder-row.ladder-5, .ladder-row.ladder-6, .ladder-row.ladder-7, .ladder-row.ladder-8, .ladder-row.ladder-9, .ladder-row.ladder-10 { background: #fef0f0; border: 1px solid #fab6b6; }
.ladder-row.ladder-3, .ladder-row.ladder-4 { background: #fdf6ec; border: 1px solid #f3d19e; }
.ladder-level { display: flex; flex-direction: column; align-items: center; min-width: 70px; }
.ladder-days { font-weight: 700; color: #f56c6c; font-size: 0.95rem; }
.ladder-count { font-size: 0.75rem; color: #909399; }
.ladder-names { display: flex; flex-wrap: wrap; gap: 4px; flex: 1; }
.ladder-tag { cursor: pointer; font-size: 0.8rem; }
.ladder-tag small { color: rgba(255,255,255,0.7); font-weight: normal; }

.stat-cards { display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); gap: 12px; margin-bottom: 20px; }
.stat-card { padding: 16px; border-radius: 12px; text-align: center; background: #f5f7fa; }
.stat-card.up { background: #fef0f0; }
.stat-card.down { background: #f0f9eb; }
.stat-card.limit-up { background: #fef0f0; }
.stat-card.limit-down { background: #f0f9eb; }
.stat-card.flat { background: #f4f4f5; }
.stat-card.avg { background: #fdf6ec; }
.stat-val { font-size: 1.4rem; font-weight: 700; color: #303133; }
.stat-card.up .stat-val { color: #f56c6c; }
.stat-card.down .stat-val { color: #67c23a; }
.stat-card.limit-up .stat-val { color: #f56c6c; }
.stat-card.limit-down .stat-val { color: #67c23a; }
.stat-card.avg .stat-val { color: #e6a23c; }
.stat-label { font-size: 0.8rem; color: #909399; margin-top: 4px; }

.chart-row { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-bottom: 16px; }
.chart-box { background: #fff; border-radius: 12px; padding: 16px; border: 1px solid #ebeef5; }
.chart-box h3 { font-size: 0.95rem; color: #606266; margin: 0 0 12px 0; }

.search-bar { display: flex; gap: 8px; margin-bottom: 16px; flex-wrap: wrap; align-items: center; }
.compact-table :deep(.el-table__cell) { padding: 4px 0; }

.report-header { margin-bottom: 20px; }
.report-header h2 { margin: 0 0 8px; font-size: 1.3rem; }
.report-meta { font-size: 0.85rem; color: #909399; }
.report-section { background: #fff; border-radius: 12px; padding: 16px; margin-bottom: 16px; border: 1px solid #ebeef5; }
.report-section h3 { margin: 0 0 12px; font-size: 1rem; color: #303133; }
.report-section h4 { font-size: 0.9rem; }

.index-report-cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 12px; }
.ir-card { padding: 12px; border-radius: 8px; text-align: center; }
.ir-card.up { background: #fef0f0; }
.ir-card.down { background: #f0f9eb; }
.ir-name { font-size: 0.8rem; color: #909399; }
.ir-price { font-size: 1.1rem; font-weight: 700; }
.ir-card.up .ir-price { color: #f56c6c; }
.ir-card.down .ir-price { color: #67c23a; }
.ir-change { font-size: 0.85rem; font-weight: 600; }
.ir-card.up .ir-change { color: #f56c6c; }
.ir-card.down .ir-change { color: #67c23a; }

.sentiment-card { border-left: 4px solid; padding: 12px 16px; border-radius: 0 8px 8px 0; background: #fafafa; }
.sentiment-main { display: flex; align-items: center; gap: 8px; margin-bottom: 10px; }
.sentiment-icon { font-size: 1.5rem; }
.sentiment-text { font-size: 1.2rem; font-weight: 600; }
.sentiment-stats { display: flex; flex-wrap: wrap; gap: 12px 20px; }
.ss-item { display: flex; gap: 6px; font-size: 0.85rem; }
.ss-label { color: #909399; }
.ss-val { font-weight: 600; }
.ss-val.up { color: #f56c6c; }
.ss-val.down { color: #67c23a; }
.ss-val.flat { color: #909399; }

.fear-greed-display { text-align: center; padding: 16px; }
.fg-value { font-size: 3rem; font-weight: 800; }
.fg-label { font-size: 1.1rem; font-weight: 600; margin-bottom: 12px; }
.fg-bar-bg { height: 12px; background: linear-gradient(90deg, #67c23a, #e6a23c, #f56c6c); border-radius: 6px; position: relative; opacity: 0.3; margin: 0 40px; }
.fg-bar { height: 100%; border-radius: 6px; position: absolute; top: 0; left: 0; opacity: 0.9; }

.nb-summary { display: flex; gap: 24px; margin-bottom: 12px; }
.nb-item { display: flex; gap: 6px; font-size: 0.9rem; }
.nb-label { color: #909399; }
.nb-val { font-weight: 700; }
.nb-val.up { color: #f56c6c; }
.nb-val.down { color: #67c23a; }

.limit-up-summary { display: flex; gap: 24px; margin-bottom: 12px; }
.lus-item { text-align: center; }
.lus-val { display: block; font-size: 1.3rem; font-weight: 700; }
.lus-val.up { color: #f56c6c; }
.lus-val.down { color: #e6a23c; }
.lus-label { font-size: 0.8rem; color: #909399; }

.industry-hot { display: flex; flex-direction: column; gap: 6px; }
.hot-item { display: flex; align-items: center; gap: 8px; font-size: 0.85rem; }
.hot-name { min-width: 80px; text-align: right; color: #606266; }
.hot-bar-bg { flex: 1; height: 14px; background: #f5f5f5; border-radius: 7px; overflow: hidden; }
.hot-bar { height: 100%; background: linear-gradient(90deg, #f56c6c, #fab6b6); border-radius: 7px; transition: width 0.3s; }
.hot-count { min-width: 40px; color: #f56c6c; font-weight: 600; }

.seat-detail { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 16px; }
.seat-col h4 { margin: 0 0 8px; font-size: 0.9rem; color: #606266; }
.seat-item { display: flex; justify-content: space-between; padding: 4px 0; font-size: 0.85rem; border-bottom: 1px solid #f5f5f5; }
.seat-name { color: #606266; }
.seat-amount { font-weight: 600; }
.seat-amount.up { color: #f56c6c; }
.seat-amount.down { color: #67c23a; }

.sector-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.sector-col h4 { margin: 0 0 8px; font-size: 0.85rem; color: #909399; }
.sector-item { display: flex; align-items: center; gap: 6px; padding: 3px 0; font-size: 0.85rem; }
.sector-rank { width: 20px; text-align: center; color: #909399; font-size: 0.8rem; }
.sector-name { flex: 1; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sector-change { min-width: 60px; text-align: right; font-weight: 600; }
.sector-change.up { color: #f56c6c; }
.sector-change.down { color: #67c23a; }

.capital-summary { display: flex; gap: 24px; margin-bottom: 12px; }
.cs-item { display: flex; gap: 6px; font-size: 0.9rem; }
.cs-label { color: #909399; }
.cs-val { font-weight: 700; }
.cs-val.up { color: #f56c6c; }
.cs-val.down { color: #67c23a; }

.empty-tip { text-align: center; color: #909399; padding: 40px 0; font-size: 0.9rem; }

.stock-link { color: #409eff; cursor: pointer; text-decoration: none; font-weight: 500; }
.stock-link:hover { text-decoration: underline; color: #66b1ff; }
.notes-cell { display: flex; align-items: center; cursor: pointer; min-height: 24px; }
.notes-cell:hover { color: #409eff; }
.notes-placeholder { color: #c0c4cc; font-style: italic; }

.kline-header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.kline-info { font-size: 0.85rem; color: #909399; display: flex; gap: 12px; align-items: center; }

.diag-section { margin-bottom: 16px; }
.diag-section h4 { margin: 0 0 10px; font-size: 0.95rem; color: #303133; }
.diag-info-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(140px, 1fr)); gap: 10px; }
.diag-info-item { display: flex; flex-direction: column; gap: 2px; padding: 8px 12px; background: #f5f7fa; border-radius: 8px; }
.di-label { font-size: 0.75rem; color: #909399; }
.di-val { font-size: 0.9rem; font-weight: 600; color: #303133; word-break: break-all; }

.concept-tags { display: flex; flex-wrap: wrap; gap: 6px; }
.concept-tag { font-size: 0.8rem; }

.diag-detail-grid { display: grid; grid-template-columns: repeat(2, 1fr); gap: 6px; max-height: 200px; overflow-y: auto; }
.diag-detail-item { display: flex; justify-content: space-between; padding: 4px 8px; font-size: 0.8rem; border-bottom: 1px solid #f5f5f5; }
.dd-key { color: #909399; }
.dd-val { color: #303133; font-weight: 500; }

.up { color: #f56c6c; }
.down { color: #67c23a; }

@media (max-width: 768px) {
  .chart-row { grid-template-columns: 1fr; }
  .stat-cards { grid-template-columns: repeat(3, 1fr); }
  .sector-grid { grid-template-columns: 1fr; }
  .index-cards { grid-template-columns: 1fr; }
  .index-report-cards { grid-template-columns: 1fr; }
  .gauge-stats { grid-template-columns: repeat(2, 1fr); }
  .thermo-stats { grid-template-columns: repeat(2, 1fr); }
  .seat-detail { grid-template-columns: 1fr; }
  .sentiment-stats { gap: 8px 12px; }
  .limit-up-summary { gap: 16px; }
  .nb-summary { flex-wrap: wrap; gap: 12px; }
  .diag-info-grid { grid-template-columns: repeat(2, 1fr); }
  .diag-detail-grid { grid-template-columns: 1fr; }
}

</style>

<style>
:root[data-theme="dark"] .stock-container { color: var(--cute-text-main); }
:root[data-theme="dark"] .stock-header h1 { color: var(--cute-text-main); }
:root[data-theme="dark"] .stat-card { background: var(--cute-bg-card); }
:root[data-theme="dark"] .stat-val { color: var(--cute-text-main); }
:root[data-theme="dark"] .stat-card.up { background: rgba(245,108,108,0.1); }
:root[data-theme="dark"] .stat-card.down { background: rgba(103,194,58,0.1); }
:root[data-theme="dark"] .stat-card.limit-up { background: rgba(245,108,108,0.1); }
:root[data-theme="dark"] .stat-card.limit-down { background: rgba(103,194,58,0.1); }
:root[data-theme="dark"] .stat-card.avg { background: rgba(230,162,60,0.1); }
:root[data-theme="dark"] .chart-box { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .chart-box h3 { color: var(--cute-text-main); }
:root[data-theme="dark"] .report-section { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .report-section h3, :root[data-theme="dark"] .report-section h4 { color: var(--cute-text-main); }
:root[data-theme="dark"] .report-header h2 { color: var(--cute-text-main); }
:root[data-theme="dark"] .sentiment-card { background: rgba(0,0,0,0.2); }
:root[data-theme="dark"] .hot-bar-bg { background: #333; }
:root[data-theme="dark"] .gauge-card { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .index-card { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .idx-price { color: var(--cute-text-main); }
:root[data-theme="dark"] .fg-bar-bg { opacity: 0.2; }
:root[data-theme="dark"] .thermo-card { background: var(--cute-bg-card); border-color: var(--cute-border); }
:root[data-theme="dark"] .ladder-row { background: rgba(0,0,0,0.2); }
:root[data-theme="dark"] .diag-info-item { background: rgba(0,0,0,0.2); }
:root[data-theme="dark"] .diag-section h4 { color: var(--cute-text-main); }
</style>
