<template>
  <div class="resume">
    <div class="basic" v-if="data.basicInfo">
      <h3 class="name">{{ data.basicInfo.name || '未填写姓名' }}</h3>
      <div class="contact">
        <span v-for="(v, k) in basicFields" :key="k">
          <template v-if="data.basicInfo[k]">{{ v }}：{{ data.basicInfo[k] }}</template>
        </span>
      </div>
    </div>

    <section v-if="data.education && data.education.length">
      <h4>教育经历</h4>
      <div v-for="(e, i) in data.education" :key="i" class="item">
        <div class="item-head"><b>{{ e.school }}</b><span class="muted">{{ e.degree }} · {{ e.major }}</span></div>
        <div class="muted time">{{ e.startDate }} - {{ e.endDate }}</div>
      </div>
    </section>

    <section v-if="data.workExperience && data.workExperience.length">
      <h4>工作经历</h4>
      <div v-for="(e, i) in data.workExperience" :key="i" class="item">
        <div class="item-head"><b>{{ e.company }}</b><span class="muted">{{ e.position }}</span></div>
        <div class="muted time">{{ e.startDate }} - {{ e.endDate }}</div>
        <p v-if="e.description" class="desc">{{ e.description }}</p>
      </div>
    </section>

    <section v-if="data.projectExperience && data.projectExperience.length">
      <h4>项目经历</h4>
      <div v-for="(e, i) in data.projectExperience" :key="i" class="item">
        <div class="item-head"><b>{{ e.name }}</b><span class="muted">{{ e.role }}</span></div>
        <p v-if="e.description" class="desc">{{ e.description }}</p>
        <p v-if="e.achievements" class="desc"><b>成果：</b>{{ e.achievements }}</p>
      </div>
    </section>

    <section v-if="data.skills && data.skills.length">
      <h4>技能特长</h4>
      <div class="tags">
        <el-tag v-for="(s, i) in data.skills" :key="i" size="small" effect="light">{{ s }}</el-tag>
      </div>
    </section>

    <section v-if="data.certificates && data.certificates.length">
      <h4>证书</h4>
      <div class="tags">
        <el-tag v-for="(c, i) in data.certificates" :key="i" size="small" type="info" effect="light">{{ c }}</el-tag>
      </div>
    </section>

    <section v-if="data.selfEvaluation">
      <h4>自我评价</h4>
      <p class="desc">{{ data.selfEvaluation }}</p>
    </section>
  </div>
</template>

<script setup>
defineProps({
  data: { type: Object, default: () => ({}) }
})

const basicFields = [
  ['phone', '电话'],
  ['email', '邮箱'],
  ['city', '城市'],
  ['targetJob', '求职意向'],
  ['yearsOfExperience', '工作年限']
]
</script>

<style scoped>
.resume { font-size: 14px; color: var(--text-primary); }
.basic { margin-bottom: 20px; padding-bottom: 16px; border-bottom: 1px solid var(--border-light); }
.name { font-size: 22px; font-weight: 650; color: var(--text-strong); letter-spacing: -0.02em; margin-bottom: 8px; }
.contact { color: var(--text-tertiary); font-size: 13px; }
.contact span { margin-right: 18px; }
section { margin-bottom: 22px; }
section h4 {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-strong);
  margin-bottom: 12px;
  padding-left: 9px;
  border-left: 3px solid var(--brand-500);
  line-height: 1.2;
}
.item { margin-bottom: 14px; }
.item-head b { font-size: 14px; color: var(--text-strong); }
.item-head .muted { margin-left: 10px; color: var(--text-tertiary); font-size: 13px; }
.time { font-size: 12px; }
.desc { color: var(--text-secondary); margin-top: 6px; line-height: 1.8; }
.muted { color: var(--text-tertiary); }
.tags { margin-top: 4px; display: flex; flex-wrap: wrap; gap: 6px; }
.tags :deep(.el-tag) { margin: 0; }
</style>
