<template>
  <el-container class="home-container">
    <!-- 侧边栏 -->
    <el-aside width="220px" class="home-aside">
      <div class="aside-header">
        <h2 class="aside-title">小智办公</h2>
      </div>
      <el-menu
        :default-active="currentRoute"
        router
        class="aside-menu"
      >
        <el-menu-item index="/chat">
          <el-icon><ChatLineSquare /></el-icon>
          <span>AI 聊天助手</span>
        </el-menu-item>
        <el-sub-menu index="/correction">
          <template #title>
            <el-icon><EditPen /></el-icon>
            <span>文档纠错</span>
          </template>
          <el-menu-item index="/correction">
            <el-icon><Upload /></el-icon>
            <span>在线纠错</span>
          </el-menu-item>
          <el-menu-item index="/correction/history">
            <el-icon><Document /></el-icon>
            <span>审核历史</span>
          </el-menu-item>
        </el-sub-menu>
        <el-sub-menu index="/review">
          <template #title>
            <el-icon><Tickets /></el-icon>
            <span>智能审核</span>
          </template>
          <el-menu-item index="/review">
            <el-icon><Upload /></el-icon>
            <span>发起审核</span>
          </el-menu-item>
          <el-menu-item index="/review/rules">
            <el-icon><Setting /></el-icon>
            <span>规则配置</span>
          </el-menu-item>
        </el-sub-menu>
      </el-menu>

      <!-- 底部用户信息 -->
      <div class="aside-footer">
        <el-dropdown trigger="click" @command="handleCommand">
          <div class="user-info">
            <el-avatar :size="32">
              {{ userStore.userInfo?.nickname?.charAt(0) || 'U' }}
            </el-avatar>
            <span class="username">{{ userStore.userInfo?.nickname || '用户' }}</span>
          </div>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="logout">退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </div>
    </el-aside>

    <!-- 主内容区 -->
    <el-main class="home-main">
      <router-view />
    </el-main>
  </el-container>
</template>

<script setup lang="ts">
import { computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ChatLineSquare, EditPen, Upload, Document, Tickets, Setting } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const currentRoute = computed(() => route.path)

onMounted(() => {
  if (userStore.isLoggedIn && !userStore.userInfo) {
    userStore.fetchUserInfo()
  }
})

function handleCommand(command: string) {
  if (command === 'logout') {
    userStore.logout()
  }
}
</script>

<style scoped>
.home-container {
  height: 100vh;
}

.home-aside {
  background-color: #304156;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.aside-header {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}

.aside-title {
  color: #fff;
  font-size: 20px;
  font-weight: 600;
}

.aside-menu {
  flex: 1;
  border-right: none;
}

.aside-menu .el-menu-item {
  color: #bfcbd9;
}

.aside-menu .el-menu-item.is-active {
  color: #409eff;
  background-color: rgba(64, 158, 255, 0.1);
}

.aside-menu .el-menu-item:hover {
  background-color: rgba(255, 255, 255, 0.05);
}

.aside-footer {
  padding: 12px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #bfcbd9;
}

.username {
  font-size: 14px;
}

.home-main {
  background-color: #f5f7fa;
  padding: 20px;
  overflow-y: auto;
}
</style>
