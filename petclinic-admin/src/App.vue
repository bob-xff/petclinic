<template>
  <el-config-provider :locale="zhCn">
    <router-view />
  </el-config-provider>
</template>

<script setup>
import zhCn from 'element-plus/es/locale/lang/zh-cn'
</script>

<style>
/* 全局根重置 */
html,
body {
  margin: 0;
  padding: 0;
  height: 100%;
}
</style>
