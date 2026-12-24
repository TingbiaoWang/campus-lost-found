<script setup>
import { RefreshLeft } from '@element-plus/icons-vue'
import { sidebarStyles, startPages, themes } from '../../config/preferences'
import AppearanceSwatches from './AppearanceSwatches.vue'
import {
  preferences,
  preferencesCanSave,
  resetPreferences,
  updatePreferences,
} from '../../stores/preferences'
</script>

<template>
  <section class="appearance-settings" aria-labelledby="appearance-title">
    <header class="settings-header">
      <div>
        <h2 id="appearance-title">外观与使用偏好</h2>
        <p>修改立即生效，自动保存到当前浏览器中的此账号。</p>
      </div>
      <el-button :icon="RefreshLeft" @click="resetPreferences">恢复默认</el-button>
    </header>
    <el-alert
      v-if="!preferencesCanSave"
      type="warning"
      title="当前浏览器无法保存偏好，修改仅在本次打开时生效。"
      :closable="false"
      show-icon
    />

    <fieldset class="settings-group">
      <legend>主题色</legend>
      <p>应用于顶栏、主要按钮、导航和选中状态。</p>
      <AppearanceSwatches
        name="campus-theme"
        :model-value="preferences.theme"
        :options="themes"
        @update:model-value="(theme) => updatePreferences({ theme })"
      />
    </fieldset>

    <fieldset class="settings-group">
      <legend>侧栏配色</legend>
      <p>应用于桌面侧栏和手机导航抽屉，「跟随主题」会随上方配色一起变化。</p>
      <AppearanceSwatches
        name="campus-sidebar"
        mode="sidebar"
        :model-value="preferences.sidebarStyle"
        :options="sidebarStyles"
        @update:model-value="(sidebarStyle) => updatePreferences({ sidebarStyle })"
      />
    </fieldset>

    <section class="settings-group" aria-labelledby="navigation-settings">
      <h3 id="navigation-settings">布局与入口</h3>
      <div class="setting-row">
        <div>
          <strong>收起桌面侧栏</strong>
          <p>收起后为内容区腾出更多空间。</p>
        </div>
        <el-switch
          aria-label="收起桌面侧栏"
          :model-value="preferences.sidebarCollapsed"
          @change="(value) => updatePreferences({ sidebarCollapsed: value })"
        />
      </div>
      <div class="setting-row">
        <div>
          <strong>默认入口</strong>
          <p>从登录页或站点根地址进入时打开此页面。</p>
        </div>
        <el-select
          aria-label="默认入口"
          class="start-page"
          :model-value="preferences.startPage"
          @change="(value) => updatePreferences({ startPage: value })"
        >
          <el-option
            v-for="page in startPages"
            :key="page.value"
            :label="page.label"
            :value="page.value"
          />
        </el-select>
      </div>
      <div class="setting-row">
        <div>
          <strong>表格密度</strong>
          <p>适用于我的发布、审核、认领和后台管理列表。</p>
        </div>
        <el-radio-group
          aria-label="表格密度"
          :model-value="preferences.tableDensity"
          @change="(value) => updatePreferences({ tableDensity: value })"
        >
          <el-radio-button value="comfortable">舒适</el-radio-button>
          <el-radio-button value="compact">紧凑</el-radio-button>
        </el-radio-group>
      </div>
    </section>
  </section>
</template>

<style scoped>
.appearance-settings {
  display: grid;
  gap: 18px;
}
.settings-header {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
}
.settings-header h2 {
  margin: 0;
  font-size: 19px;
}
.settings-header p,
.setting-row p,
.settings-group > p {
  color: var(--campus-muted);
  font-size: 13px;
  line-height: 1.55;
  margin-top: 4px;
}
.settings-group > p {
  margin: 0 0 11px;
}
.settings-group {
  min-width: 0;
  margin: 0;
  padding: 12px 16px;
  border: 1px solid var(--campus-border);
  border-radius: 12px;
}
legend,
.settings-group h3 {
  font-size: 15px;
  font-weight: 650;
}
legend {
  padding: 0 5px;
}
.settings-group h3 {
  margin: 3px 0 7px;
}
.setting-row {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 12px 20px;
  padding: 11px 0;
}
.setting-row + .setting-row {
  border-top: 1px solid var(--campus-border);
}
.setting-row strong {
  font-size: 14px;
}
.start-page {
  width: min(172px, 100%);
}
</style>
