<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { RouterLink, RouterView } from 'vue-router'
import { navigationItems } from './router'
import {
  authorizationState,
  loadCurrentAuthorization,
} from './features/authorization/authorizationState'

const visibleNavigationItems = computed(() =>
  navigationItems.filter((item) => authorizationState.current?.routeNames.includes(item.name)),
)
const roleNames = computed(() => {
  const current = authorizationState.current
  if (!current) return '未授權角色'
  const labels = current.roleNamesZhTw?.length ? current.roleNamesZhTw : current.roleCodes
  return labels.length ? labels.join('、') : '未授權角色'
})

onMounted(loadCurrentAuthorization)
</script>

<template>
  <main class="app-shell">
    <section class="workspace">
      <header class="topbar">
        <div>
          <p class="eyebrow">新契約作業系統</p>
          <h1>保單新契約作業</h1>
        </div>
        <dl v-if="authorizationState.current" class="current-user-summary">
          <div>
            <dt>使用者帳號</dt>
            <dd>{{ authorizationState.current.userId }}</dd>
          </div>
          <div>
            <dt>角色</dt>
            <dd>{{ roleNames }}</dd>
          </div>
        </dl>
      </header>
      <div class="work-layout">
        <nav class="side-menu" aria-label="新契約功能">
          <RouterLink
            v-for="item in visibleNavigationItems"
            :key="item.name"
            :to="{ name: item.name }"
          >
            <span class="menu-icon" aria-hidden="true">{{ item.icon }}</span
            >{{ item.label }}
          </RouterLink>
        </nav>
        <section class="work-content">
          <RouterView />
        </section>
      </div>
    </section>
  </main>
</template>
