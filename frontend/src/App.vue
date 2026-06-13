<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import {
  Activity,
  Ban,
  BookOpen,
  CheckCircle2,
  ClipboardCheck,
  Copy,
  Database,
  FileCheck2,
  Link2,
  ListChecks,
  LogIn,
  LogOut,
  PlayCircle,
  RefreshCw,
  RotateCcw,
  ScrollText,
  Search,
  ShieldCheck,
  Upload,
  UserPlus,
  UserRound
} from "lucide-vue-next";
import { api } from "./api";
import type {
  AccountView,
  AuditLog,
  CourseOffering,
  Credential,
  GradeSubmission,
  Role,
  SystemOverview,
  UserSession,
  VerificationLog,
  VerifyResponse
} from "./types";

type TabKey = "demo" | "teacher" | "registrar" | "student" | "verify" | "audit" | "admin";
type DemoStepKey = "teacher" | "submit" | "registrar" | "approve" | "issue" | "verify";
type DemoStepStatus = "pending" | "running" | "done" | "failed";
type DemoStep = {
  key: DemoStepKey;
  label: string;
  detail: string;
  status: DemoStepStatus;
};

const accounts = [
  { username: "admin", password: "666666", label: "管理员" },
  { username: "teacher", password: "teacher123", label: "教师" },
  { username: "registrar", password: "registrar123", label: "教务" },
  { username: "student", password: "student123", label: "学生" },
  { username: "auditor", password: "auditor123", label: "审计" }
];

const tabs: Array<{ key: TabKey; label: string; icon: typeof Upload }> = [
  { key: "demo", label: "演示驾驶舱", icon: Activity },
  { key: "teacher", label: "教师录入", icon: Upload },
  { key: "registrar", label: "教务审核", icon: ClipboardCheck },
  { key: "student", label: "学生中心", icon: FileCheck2 },
  { key: "verify", label: "公开验真", icon: Search },
  { key: "audit", label: "审计日志", icon: ScrollText },
  { key: "admin", label: "账号授权", icon: ShieldCheck }
];

const session = ref<UserSession | null>(null);
const activeTab = ref<TabKey>("demo");
const authMode = ref<"login" | "register">("login");
const courses = ref<CourseOffering[]>([]);
const submissions = ref<GradeSubmission[]>([]);
const credentials = ref<Credential[]>([]);
const auditLogs = ref<AuditLog[]>([]);
const verificationLogs = ref<VerificationLog[]>([]);
const accountRows = ref<AccountView[]>([]);
const systemOverview = ref<SystemOverview | null>(null);
const demoCredential = ref<Credential | null>(null);
const demoSteps = ref<DemoStep[]>(makeDemoSteps());
const selectedRecordId = ref("");
const busy = ref(false);
const notice = ref("");
const error = ref("");

const loginForm = reactive({
  username: "admin",
  password: "666666"
});

const registerForm = reactive({
  username: "",
  password: "",
  displayName: "",
  userNo: "",
  role: "STUDENT" as Role
});

const gradeForm = reactive({
  courseOfferingId: 1,
  studentNo: "2023123456",
  studentName: "陈一",
  rawScore: 93.5,
  finalGrade: "A",
  gradePoint: 4.0,
  remark: "课程成绩已复核"
});

const verifyForm = reactive({
  recordId: "",
  credentialJson: "",
  digestHex: ""
});

const correctForm = reactive({
  rawScore: 95,
  finalGrade: "A",
  gradePoint: 4.0,
  reason: "复查后更正成绩"
});

const verifyResult = ref<VerifyResponse | null>(null);

function makeDemoSteps(): DemoStep[] {
  return [
    { key: "teacher", label: "教师登录", detail: "teacher", status: "pending" },
    { key: "submit", label: "提交成绩", detail: "待生成", status: "pending" },
    { key: "registrar", label: "教务登录", detail: "registrar", status: "pending" },
    { key: "approve", label: "审核通过", detail: "等待记录", status: "pending" },
    { key: "issue", label: "签发上链", detail: "等待凭证", status: "pending" },
    { key: "verify", label: "公开验真", detail: "等待结果", status: "pending" }
  ];
}

const currentCredential = computed(() => credentials.value.find((item) => item.recordId === selectedRecordId.value));
const activeCredentials = computed(() => credentials.value.filter((item) => item.recordStatus === "ACTIVE"));
const pendingSubmissions = computed(() => submissions.value.filter((item) => item.approvalStatus === "SUBMITTED"));
const approvedSubmissions = computed(() => submissions.value.filter((item) => item.approvalStatus === "APPROVED"));
const visibleTabs = computed(() => tabs.filter((tab) => tab.key !== "admin" || session.value?.role === "SYS_ADMIN"));
const pendingAccounts = computed(() => accountRows.value.filter((item) => !item.enabled));
const roleOptions: Array<{ value: Role; label: string }> = [
  { value: "STUDENT", label: "学生" },
  { value: "TEACHER", label: "教师" },
  { value: "REGISTRAR", label: "教务管理员" },
  { value: "AUDITOR", label: "审计员" }
];

onMounted(async () => {
  await refreshOverview();
});

async function quickLogin(username: string, password: string, tab: TabKey) {
  await run(async () => {
    session.value = await api.login(username, password);
    activeTab.value = tab;
    notice.value = `已登录：${session.value.displayName}`;
    await refreshAll();
  });
}

async function loginWithForm() {
  await run(async () => {
    session.value = await api.login(loginForm.username, loginForm.password);
    activeTab.value = defaultTabForRole(session.value.role);
    notice.value = `已登录：${session.value.displayName}`;
    await refreshAll();
  });
}

async function registerAccount() {
  await run(async () => {
    const response = await api.register({ ...registerForm });
    notice.value = response.message;
    if (response.canLogin) {
      session.value = await api.login(registerForm.username, registerForm.password);
      activeTab.value = defaultTabForRole(session.value.role);
      await refreshAll();
    } else {
      authMode.value = "login";
      loginForm.username = registerForm.username;
      loginForm.password = "";
    }
  });
}

function logout() {
  session.value = null;
  submissions.value = [];
  credentials.value = [];
  auditLogs.value = [];
  verificationLogs.value = [];
  accountRows.value = [];
  activeTab.value = "demo";
  notice.value = "已退出";
}

async function refreshOverview() {
  systemOverview.value = await api.systemOverview();
}

async function refreshAll() {
  await refreshOverview();
  if (!session.value) return;
  const token = session.value.token;
  courses.value = await api.courses(token);
  submissions.value = await api.submissions(token);
  credentials.value = await api.credentials(token);
  if (["AUDITOR", "REGISTRAR", "SYS_ADMIN"].includes(session.value.role)) {
    auditLogs.value = await api.auditLogs(token);
    verificationLogs.value = await api.verificationLogs(token);
  }
  if (session.value.role === "SYS_ADMIN") {
    accountRows.value = await api.accounts(token);
  }
  if (courses.value[0] && !gradeForm.courseOfferingId) {
    gradeForm.courseOfferingId = courses.value[0].id;
  }
  if (!selectedRecordId.value && credentials.value[0]) {
    selectedRecordId.value = credentials.value[0].recordId;
  }
}

async function runGoldenPath() {
  if (busy.value) return;
  busy.value = true;
  error.value = "";
  notice.value = "";
  activeTab.value = "demo";
  demoCredential.value = null;
  demoSteps.value = makeDemoSteps();
  let currentStep: DemoStepKey | null = null;

  try {
    currentStep = "teacher";
    setDemoStep(currentStep, "running", "登录中");
    const teacherSession = await api.login("teacher", "teacher123");
    session.value = teacherSession;
    setDemoStep(currentStep, "done", teacherSession.displayName);

    await refreshAll();
    const courseId = courses.value[0]?.id ?? gradeForm.courseOfferingId;
    const serial = new Date().toISOString().replace(/\D/g, "").slice(4, 14);
    const studentNo = `DEMO${serial}`;

    currentStep = "submit";
    setDemoStep(currentStep, "running", studentNo);
    const submission = await api.createSubmission(teacherSession.token, {
      ...gradeForm,
      courseOfferingId: courseId,
      studentNo,
      studentName: `演示学生${serial.slice(-4)}`,
      remark: `课堂黄金路径 ${new Date().toLocaleString("zh-CN")}`
    });
    setDemoStep(currentStep, "done", `#${submission.id}`);

    currentStep = "registrar";
    setDemoStep(currentStep, "running", "登录中");
    const registrarSession = await api.login("registrar", "registrar123");
    session.value = registrarSession;
    setDemoStep(currentStep, "done", registrarSession.displayName);

    currentStep = "approve";
    setDemoStep(currentStep, "running", `#${submission.id}`);
    await api.approveSubmission(registrarSession.token, submission.id);
    setDemoStep(currentStep, "done", "APPROVED");

    currentStep = "issue";
    setDemoStep(currentStep, "running", "写入链上摘要");
    const credential = await api.issueCredential(registrarSession.token, submission.id);
    selectedRecordId.value = credential.recordId;
    demoCredential.value = credential;
    verifyForm.recordId = credential.recordId;
    verifyForm.credentialJson = credential.credentialJson;
    verifyForm.digestHex = credential.digestHex;
    setDemoStep(currentStep, "done", credential.chainStatus);

    currentStep = "verify";
    setDemoStep(currentStep, "running", "核验中");
    verifyResult.value = await api.verify({
      recordId: credential.recordId,
      credentialJson: credential.credentialJson
    });
    setDemoStep(currentStep, verifyResult.value.valid ? "done" : "failed", verifyResult.value.resultCode);

    await refreshAll();
    notice.value = `黄金路径完成：${credential.recordId.slice(0, 14)}...`;
  } catch (ex) {
    if (currentStep) {
      setDemoStep(currentStep, "failed", ex instanceof Error ? ex.message : "失败");
    }
    error.value = ex instanceof Error ? ex.message : "黄金路径执行失败";
  } finally {
    busy.value = false;
  }
}

function setDemoStep(key: DemoStepKey, status: DemoStepStatus, detail: string) {
  demoSteps.value = demoSteps.value.map((step) => (step.key === key ? { ...step, status, detail } : step));
}

async function submitGrade() {
  if (!session.value) return;
  await run(async () => {
    await api.createSubmission(session.value!.token, { ...gradeForm });
    notice.value = "成绩已提交";
    await refreshAll();
  });
}

async function approve(id: number) {
  if (!session.value) return;
  await run(async () => {
    await api.approveSubmission(session.value!.token, id);
    notice.value = "成绩已审核";
    await refreshAll();
  });
}

async function issue(id: number) {
  if (!session.value) return;
  await run(async () => {
    const credential = await api.issueCredential(session.value!.token, id);
    selectedRecordId.value = credential.recordId;
    verifyForm.recordId = credential.recordId;
    verifyForm.credentialJson = credential.credentialJson;
    notice.value = "凭证已签发";
    await refreshAll();
  });
}

async function revoke(recordId: string) {
  if (!session.value) return;
  await run(async () => {
    await api.revokeCredential(session.value!.token, recordId, "教务管理员吊销");
    notice.value = "凭证已吊销";
    await refreshAll();
  });
}

async function correct(recordId: string) {
  if (!session.value) return;
  await run(async () => {
    const credential = await api.correctCredential(session.value!.token, recordId, { ...correctForm });
    selectedRecordId.value = credential.recordId;
    verifyForm.recordId = credential.recordId;
    verifyForm.credentialJson = credential.credentialJson;
    notice.value = "凭证已更正并签发新版本";
    await refreshAll();
  });
}

async function verifyCredential() {
  await run(async () => {
    const payload = verifyForm.credentialJson.trim()
      ? { recordId: verifyForm.recordId, credentialJson: verifyForm.credentialJson }
      : { recordId: verifyForm.recordId, digestHex: verifyForm.digestHex };
    verifyResult.value = await api.verify(payload);
    notice.value = "验真完成";
    if (session.value && ["AUDITOR", "REGISTRAR", "SYS_ADMIN"].includes(session.value.role)) {
      auditLogs.value = await api.auditLogs(session.value.token);
      verificationLogs.value = await api.verificationLogs(session.value.token);
    }
  });
}

function loadCredentialForVerify(credential: Credential) {
  verifyForm.recordId = credential.recordId;
  verifyForm.credentialJson = credential.credentialJson;
  verifyForm.digestHex = credential.digestHex;
  activeTab.value = "verify";
}

async function copyText(text: string) {
  await navigator.clipboard.writeText(text);
  notice.value = "已复制";
}

async function authorizeAccount(id: number) {
  if (!session.value) return;
  await run(async () => {
    await api.authorizeAccount(session.value!.token, id);
    notice.value = "账号已授权";
    accountRows.value = await api.accounts(session.value!.token);
  });
}

async function disableAccount(id: number) {
  if (!session.value) return;
  await run(async () => {
    await api.disableAccount(session.value!.token, id);
    notice.value = "账号已禁用";
    accountRows.value = await api.accounts(session.value!.token);
  });
}

async function run(task: () => Promise<void>) {
  busy.value = true;
  error.value = "";
  try {
    await task();
  } catch (ex) {
    error.value = ex instanceof Error ? ex.message : "操作失败";
  } finally {
    busy.value = false;
  }
}

function statusClass(value: string) {
  const normalized = value.toUpperCase();
  return {
    ok: ["APPROVED", "ANCHORED", "ACTIVE", "VALID", "OK", "READY", "DONE", "ENABLED"].includes(normalized),
    warn: ["SUBMITTED", "PENDING_CHAIN", "RUNNING", "PENDING", "PENDING_AUTH", "CHECK_CHAIN_CONFIG"].includes(normalized),
    danger: ["FAILED", "REVOKED", "SUPERSEDED", "MISMATCH", "CHAIN_REJECTED", "DISABLED"].includes(normalized)
  };
}

function canIssue(item: GradeSubmission) {
  return item.approvalStatus === "APPROVED"
    && !["ANCHORED", "PENDING_CHAIN"].includes(item.chainStatus);
}

function defaultTabForRole(role: Role): TabKey {
  if (role === "TEACHER") return "teacher";
  if (role === "REGISTRAR") return "registrar";
  if (role === "STUDENT") return "student";
  if (role === "AUDITOR") return "audit";
  return "admin";
}

function quickLoginTab(username: string): TabKey {
  if (username === "teacher") return "teacher";
  if (username === "registrar") return "registrar";
  if (username === "student") return "student";
  if (username === "auditor") return "audit";
  return "admin";
}

function roleLabel(role: Role) {
  return roleOptions.find((item) => item.value === role)?.label ?? "管理员";
}
</script>

<template>
  <div class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <div class="brand-mark"><ShieldCheck :size="22" /></div>
        <div>
          <strong>成绩认证</strong>
          <span>Course Credential</span>
        </div>
      </div>

      <nav class="nav-list" aria-label="工作区">
        <button
          v-for="tab in visibleTabs"
          :key="tab.key"
          :class="{ active: activeTab === tab.key }"
          type="button"
          @click="activeTab = tab.key"
        >
          <component :is="tab.icon" :size="18" />
          <span>{{ tab.label }}</span>
        </button>
      </nav>

      <div class="account-panel">
        <div class="auth-tabs" role="tablist" aria-label="账号操作">
          <button type="button" :class="{ active: authMode === 'login' }" @click="authMode = 'login'">
            <LogIn :size="15" />
            <span>登录</span>
          </button>
          <button type="button" :class="{ active: authMode === 'register' }" @click="authMode = 'register'">
            <UserPlus :size="15" />
            <span>注册</span>
          </button>
        </div>

        <form v-if="authMode === 'login'" class="auth-form" @submit.prevent="loginWithForm">
          <label>
            <span>账号</span>
            <input v-model="loginForm.username" autocomplete="username" />
          </label>
          <label>
            <span>密码</span>
            <input v-model="loginForm.password" type="password" autocomplete="current-password" />
          </label>
          <button class="primary-action" type="submit" :disabled="busy">
            <LogIn :size="15" />
            <span>登录系统</span>
          </button>
        </form>

        <form v-else class="auth-form" @submit.prevent="registerAccount">
          <label>
            <span>账号</span>
            <input v-model="registerForm.username" autocomplete="username" />
          </label>
          <label>
            <span>密码</span>
            <input v-model="registerForm.password" type="password" autocomplete="new-password" />
          </label>
          <label>
            <span>姓名</span>
            <input v-model="registerForm.displayName" />
          </label>
          <label>
            <span>学号/工号</span>
            <input v-model="registerForm.userNo" />
          </label>
          <label>
            <span>账号类型</span>
            <select v-model="registerForm.role">
              <option v-for="role in roleOptions" :key="role.value" :value="role.value">{{ role.label }}</option>
            </select>
          </label>
          <button class="primary-action" type="submit" :disabled="busy">
            <UserPlus :size="15" />
            <span>提交注册</span>
          </button>
        </form>

        <div class="panel-label">快捷演示</div>
        <button
          v-for="account in accounts"
          :key="account.username"
          class="account-button"
          type="button"
          @click="quickLogin(account.username, account.password, quickLoginTab(account.username))"
        >
          <LogIn :size="16" />
          <span>{{ account.label }}</span>
        </button>
      </div>
    </aside>

    <main class="workspace">
      <header class="topbar">
        <div>
          <h1>课程成绩链上认证工作台</h1>
          <p>链下成绩管理、链上摘要存证、公开验真</p>
        </div>
        <div class="identity" v-if="session">
          <UserRound :size="18" />
          <span>{{ session.displayName }}</span>
          <em>{{ session.role }}</em>
          <button type="button" class="icon-button" title="刷新" @click="refreshAll">
            <RefreshCw :size="17" />
          </button>
          <button type="button" class="icon-button" title="退出" @click="logout">
            <LogOut :size="17" />
          </button>
        </div>
      </header>

      <div class="notice-row" aria-live="polite">
        <span v-if="notice" class="notice ok">{{ notice }}</span>
        <span v-if="error" class="notice error">{{ error }}</span>
        <span v-if="busy" class="notice busy">处理中...</span>
      </div>

      <section v-if="activeTab === 'demo'" class="section-grid demo-grid">
        <section class="panel">
          <div class="panel-heading">
            <Activity :size="19" />
            <h2>系统总览</h2>
          </div>
          <div v-if="systemOverview" class="overview-stack">
            <div class="readiness-row">
              <span class="status" :class="statusClass(systemOverview.readiness)">{{ systemOverview.readiness }}</span>
              <strong>{{ systemOverview.readinessMessage }}</strong>
              <small>{{ systemOverview.generatedAt.replace('T', ' ').slice(0, 19) }}</small>
            </div>
            <div class="metric-board">
              <div>
                <span>课程</span>
                <strong>{{ systemOverview.totalCourses }}</strong>
              </div>
              <div>
                <span>成绩</span>
                <strong>{{ systemOverview.totalSubmissions }}</strong>
                <em>{{ systemOverview.submittedSubmissions }} 待审</em>
              </div>
              <div>
                <span>凭证</span>
                <strong>{{ systemOverview.totalCredentials }}</strong>
                <em>{{ systemOverview.activeCredentials }} 有效</em>
              </div>
              <div>
                <span>验真</span>
                <strong>{{ systemOverview.totalVerificationLogs }}</strong>
              </div>
            </div>
            <div class="chain-facts">
              <div>
                <Link2 :size="16" />
                <span>链模式</span>
                <strong>{{ systemOverview.chainMode }}</strong>
              </div>
              <div>
                <Database :size="16" />
                <span>链 ID</span>
                <strong>{{ systemOverview.chainId }}</strong>
              </div>
              <div>
                <ShieldCheck :size="16" />
                <span>合约</span>
                <code>{{ systemOverview.contractAddress || 'mock' }}</code>
              </div>
              <div>
                <ScrollText :size="16" />
                <span>审计</span>
                <strong>{{ systemOverview.totalAuditLogs }}</strong>
              </div>
            </div>
          </div>
          <div v-else class="empty-state compact">系统概览加载中</div>
        </section>

        <section class="panel">
          <div class="panel-heading">
            <ListChecks :size="19" />
            <h2>黄金路径</h2>
          </div>
          <div class="demo-steps">
            <div v-for="(step, index) in demoSteps" :key="step.key" class="demo-step" :class="step.status">
              <span class="step-dot">{{ index + 1 }}</span>
              <div>
                <strong>{{ step.label }}</strong>
                <span>{{ step.detail }}</span>
              </div>
              <span class="status" :class="statusClass(step.status)">{{ step.status }}</span>
            </div>
          </div>
          <button class="primary-action" type="button" :disabled="busy" @click="runGoldenPath">
            <PlayCircle :size="17" />
            <span>运行黄金路径</span>
          </button>
        </section>

        <section class="panel demo-proof">
          <div class="panel-heading">
            <FileCheck2 :size="19" />
            <h2>本次演示凭证</h2>
          </div>
          <div v-if="demoCredential" class="proof-grid">
            <div>
              <span>recordId</span>
              <code>{{ demoCredential.recordId }}</code>
            </div>
            <div>
              <span>digestHex</span>
              <code>{{ demoCredential.digestHex }}</code>
            </div>
            <div>
              <span>状态</span>
              <strong>
                {{ demoCredential.recordStatus }}
                <em>{{ demoCredential.chainStatus }}</em>
              </strong>
            </div>
            <div class="actions">
              <button type="button" @click="copyText(demoCredential.recordId)">
                <Copy :size="15" />
                <span>ID</span>
              </button>
              <button type="button" @click="copyText(demoCredential.credentialJson)">
                <Copy :size="15" />
                <span>JSON</span>
              </button>
              <button type="button" @click="loadCredentialForVerify(demoCredential)">
                <Search :size="15" />
                <span>验真</span>
              </button>
            </div>
          </div>
          <div v-else class="empty-state compact">等待生成演示凭证</div>
        </section>
      </section>

      <section v-if="activeTab === 'teacher'" class="section-grid two">
        <form class="panel" @submit.prevent="submitGrade">
          <div class="panel-heading">
            <Upload :size="19" />
            <h2>成绩录入</h2>
          </div>
          <label>
            <span>课程</span>
            <select v-model.number="gradeForm.courseOfferingId">
              <option v-for="course in courses" :key="course.id" :value="course.id">
                {{ course.courseCode }} · {{ course.courseName }}
              </option>
            </select>
          </label>
          <label>
            <span>学号</span>
            <input v-model="gradeForm.studentNo" />
          </label>
          <label>
            <span>姓名</span>
            <input v-model="gradeForm.studentName" />
          </label>
          <div class="form-row">
            <label>
              <span>分数</span>
              <input v-model.number="gradeForm.rawScore" type="number" min="0" max="100" step="0.5" />
            </label>
            <label>
              <span>等级</span>
              <input v-model="gradeForm.finalGrade" />
            </label>
            <label>
              <span>绩点</span>
              <input v-model.number="gradeForm.gradePoint" type="number" min="0" max="5" step="0.1" />
            </label>
          </div>
          <label>
            <span>备注</span>
            <textarea v-model="gradeForm.remark" rows="3" />
          </label>
          <button class="primary-action" type="submit" :disabled="busy">
            <Upload :size="17" />
            <span>提交成绩</span>
          </button>
        </form>

        <section class="panel">
          <div class="panel-heading">
            <BookOpen :size="19" />
            <h2>最近提交</h2>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>课程</th>
                  <th>学生</th>
                  <th>成绩</th>
                  <th>审核</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in submissions" :key="item.id">
                  <td>#{{ item.id }}</td>
                  <td>{{ item.courseName }}</td>
                  <td>{{ item.studentName }}</td>
                  <td>{{ item.rawScore }} / {{ item.finalGrade }}</td>
                  <td>
                    <span class="status" :class="statusClass(item.chainStatus !== 'NONE' ? item.chainStatus : item.approvalStatus)">
                      {{ item.chainStatus !== 'NONE' ? item.chainStatus : item.approvalStatus }}
                    </span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </section>

      <section v-if="activeTab === 'registrar'" class="section-grid">
        <section class="panel">
          <div class="panel-heading">
            <ClipboardCheck :size="19" />
            <h2>成绩审核与签发</h2>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>课程</th>
                  <th>学生</th>
                  <th>成绩</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in submissions" :key="item.id">
                  <td>#{{ item.id }}</td>
                  <td>{{ item.courseName }}</td>
                  <td>{{ item.studentName }}</td>
                  <td>{{ item.rawScore }} / {{ item.finalGrade }}</td>
                  <td><span class="status" :class="statusClass(item.approvalStatus)">{{ item.approvalStatus }}</span></td>
                  <td class="actions">
                    <button v-if="item.approvalStatus === 'SUBMITTED'" type="button" @click="approve(item.id)">
                      <CheckCircle2 :size="15" />
                      <span>审核</span>
                    </button>
                    <button v-if="canIssue(item)" type="button" @click="issue(item.id)">
                      <FileCheck2 :size="15" />
                      <span>签发</span>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
          <div class="metric-line">
            <span>待审核 {{ pendingSubmissions.length }}</span>
            <span>已审核 {{ approvedSubmissions.length }}</span>
          </div>
        </section>

        <section class="panel">
          <div class="panel-heading">
            <ShieldCheck :size="19" />
            <h2>凭证维护</h2>
          </div>
          <label>
            <span>有效凭证</span>
            <select v-model="selectedRecordId">
              <option v-for="item in activeCredentials" :key="item.recordId" :value="item.recordId">
                {{ item.studentName }} · {{ item.courseName }} · {{ item.recordId.slice(0, 12) }}...
              </option>
            </select>
          </label>
          <div class="record-strip" v-if="currentCredential">
            <code>{{ currentCredential.recordId }}</code>
            <span class="status" :class="statusClass(currentCredential.recordStatus)">{{ currentCredential.recordStatus }}</span>
          </div>
          <div class="form-row">
            <label>
              <span>新分数</span>
              <input v-model.number="correctForm.rawScore" type="number" min="0" max="100" step="0.5" />
            </label>
            <label>
              <span>新等级</span>
              <input v-model="correctForm.finalGrade" />
            </label>
            <label>
              <span>新绩点</span>
              <input v-model.number="correctForm.gradePoint" type="number" min="0" max="5" step="0.1" />
            </label>
          </div>
          <label>
            <span>原因</span>
            <input v-model="correctForm.reason" />
          </label>
          <div class="button-row">
            <button type="button" :disabled="!selectedRecordId" @click="correct(selectedRecordId)">
              <RotateCcw :size="15" />
              <span>更正</span>
            </button>
            <button type="button" class="danger-action" :disabled="!selectedRecordId" @click="revoke(selectedRecordId)">
              <Ban :size="15" />
              <span>吊销</span>
            </button>
          </div>
        </section>
      </section>

      <section v-if="activeTab === 'student'" class="section-grid student-grid">
        <section class="panel">
          <div class="panel-heading">
            <BookOpen :size="19" />
            <h2>我的成绩</h2>
          </div>
          <div v-if="submissions.length > 0" class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>课程</th>
                  <th>学期</th>
                  <th>分数</th>
                  <th>等级</th>
                  <th>绩点</th>
                  <th>审核</th>
                  <th>上链</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in submissions" :key="item.id">
                  <td>#{{ item.id }}</td>
                  <td>
                    <strong>{{ item.courseName }}</strong>
                    <code>{{ item.courseCode }}</code>
                  </td>
                  <td>{{ item.termCode }}</td>
                  <td>{{ item.rawScore }}</td>
                  <td>{{ item.finalGrade }}</td>
                  <td>{{ item.gradePoint }}</td>
                  <td><span class="status" :class="statusClass(item.approvalStatus)">{{ item.approvalStatus }}</span></td>
                  <td><span class="status" :class="statusClass(item.chainStatus)">{{ item.chainStatus }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
          <div v-else class="empty-state compact">暂无成绩记录</div>
        </section>

        <section class="panel">
          <div class="panel-heading">
            <FileCheck2 :size="19" />
            <h2>我的凭证</h2>
          </div>
          <div v-if="credentials.length > 0" class="credential-list">
            <article v-for="item in credentials" :key="item.recordId" class="credential-row">
              <div>
                <strong>{{ item.courseName }}</strong>
                <span>{{ item.studentName }} · {{ item.termCode }}</span>
                <code>{{ item.recordId }}</code>
              </div>
              <span class="status" :class="statusClass(item.recordStatus)">{{ item.recordStatus }}</span>
              <div class="actions">
                <button type="button" @click="copyText(item.recordId)">
                  <Copy :size="15" />
                  <span>ID</span>
                </button>
                <button type="button" @click="copyText(item.credentialJson)">
                  <Copy :size="15" />
                  <span>JSON</span>
                </button>
                <button type="button" @click="loadCredentialForVerify(item)">
                  <Search :size="15" />
                  <span>验真</span>
                </button>
              </div>
            </article>
          </div>
          <div v-else class="empty-state compact">暂无已签发凭证</div>
        </section>
      </section>

      <section v-if="activeTab === 'verify'" class="section-grid two">
        <form class="panel" @submit.prevent="verifyCredential">
          <div class="panel-heading">
            <Search :size="19" />
            <h2>公开验真</h2>
          </div>
          <label>
            <span>recordId</span>
            <input v-model="verifyForm.recordId" placeholder="0x..." />
          </label>
          <label>
            <span>凭证 JSON</span>
            <textarea v-model="verifyForm.credentialJson" rows="9" placeholder="{...}" />
          </label>
          <label>
            <span>digestHex</span>
            <input v-model="verifyForm.digestHex" placeholder="0x..." />
          </label>
          <button class="primary-action" type="submit" :disabled="busy">
            <Search :size="17" />
            <span>提交验真</span>
          </button>
        </form>

        <section class="panel result-panel">
          <div class="panel-heading">
            <ShieldCheck :size="19" />
            <h2>验真结果</h2>
          </div>
          <div v-if="verifyResult" class="verify-result" :class="{ passed: verifyResult.valid }">
            <strong>{{ verifyResult.resultCode }}</strong>
            <span>{{ verifyResult.message }}</span>
            <dl>
              <div>
                <dt>记录状态</dt>
                <dd><span class="status" :class="statusClass(verifyResult.recordStatus)">{{ verifyResult.recordStatus }}</span></dd>
              </div>
              <div>
                <dt>链上状态</dt>
                <dd><span class="status" :class="statusClass(verifyResult.chainStatus)">{{ verifyResult.chainStatus }}</span></dd>
              </div>
              <div>
                <dt>摘要比对</dt>
                <dd>{{ verifyResult.digestMatched ? 'MATCH' : 'MISMATCH' }}</dd>
              </div>
              <div>
                <dt>链上验签</dt>
                <dd>{{ verifyResult.chainAccepted ? 'ACCEPTED' : 'REJECTED' }}</dd>
              </div>
              <div>
                <dt>区块高度</dt>
                <dd>{{ verifyResult.blockNo ?? '-' }}</dd>
              </div>
              <div>
                <dt>交易哈希</dt>
                <dd>{{ verifyResult.txHash ?? '-' }}</dd>
              </div>
              <div>
                <dt>摘要</dt>
                <dd>{{ verifyResult.digestHex }}</dd>
              </div>
              <div>
                <dt>链网络</dt>
                <dd>{{ verifyResult.chainMode }} / {{ verifyResult.chainId }}</dd>
              </div>
              <div>
                <dt>合约</dt>
                <dd>{{ verifyResult.contractAddress || 'mock' }}</dd>
              </div>
              <div>
                <dt>签发人</dt>
                <dd>{{ verifyResult.chainIssuer || '-' }}</dd>
              </div>
              <div>
                <dt>元数据</dt>
                <dd>{{ verifyResult.metadataUri || '-' }}</dd>
              </div>
              <div>
                <dt>前序版本</dt>
                <dd>{{ verifyResult.chainSupersedesRecordId || verifyResult.supersedesRecordId || '-' }}</dd>
              </div>
            </dl>
          </div>
          <div v-else class="empty-state">等待验真结果</div>
        </section>
      </section>

      <section v-if="activeTab === 'audit'" class="section-grid two">
        <section class="panel">
          <div class="panel-heading">
            <ScrollText :size="19" />
            <h2>操作审计</h2>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>时间</th>
                  <th>操作者</th>
                  <th>动作</th>
                  <th>对象</th>
                  <th>结果</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in auditLogs" :key="item.id">
                  <td>{{ item.createdAt.replace('T', ' ').slice(0, 19) }}</td>
                  <td>{{ item.actor }}</td>
                  <td>{{ item.action }}</td>
                  <td>{{ item.targetType }} / {{ item.targetId }}</td>
                  <td><span class="status" :class="statusClass(item.resultCode)">{{ item.resultCode }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <section class="panel">
          <div class="panel-heading">
            <Search :size="19" />
            <h2>验真日志</h2>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>时间</th>
                  <th>recordId</th>
                  <th>类型</th>
                  <th>结果</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in verificationLogs" :key="item.id">
                  <td>{{ item.createdAt.replace('T', ' ').slice(0, 19) }}</td>
                  <td><code>{{ item.recordId.slice(0, 14) }}...</code></td>
                  <td>{{ item.requestType }}</td>
                  <td><span class="status" :class="statusClass(item.resultCode)">{{ item.resultCode }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </section>

      <section v-if="activeTab === 'admin'" class="section-grid">
        <section class="panel">
          <div class="panel-heading">
            <ShieldCheck :size="19" />
            <h2>账号授权</h2>
          </div>
          <div class="metric-line">
            <span>待授权 {{ pendingAccounts.length }}</span>
            <span>总账号 {{ accountRows.length }}</span>
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>账号</th>
                  <th>姓名</th>
                  <th>学号/工号</th>
                  <th>类型</th>
                  <th>状态</th>
                  <th>注册时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in accountRows" :key="item.id">
                  <td><strong>{{ item.username }}</strong></td>
                  <td>{{ item.displayName }}</td>
                  <td><code>{{ item.userNo }}</code></td>
                  <td>{{ roleLabel(item.role) }}</td>
                  <td>
                    <span class="status" :class="statusClass(item.enabled ? 'ENABLED' : 'PENDING_AUTH')">
                      {{ item.enabled ? 'ENABLED' : 'PENDING_AUTH' }}
                    </span>
                  </td>
                  <td>{{ item.createdAt.replace('T', ' ').slice(0, 19) }}</td>
                  <td class="actions">
                    <button v-if="!item.enabled" type="button" @click="authorizeAccount(item.id)">
                      <CheckCircle2 :size="15" />
                      <span>授权</span>
                    </button>
                    <button
                      v-else
                      type="button"
                      class="danger-action"
                      :disabled="item.id === session?.id"
                      @click="disableAccount(item.id)"
                    >
                      <Ban :size="15" />
                      <span>禁用</span>
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </section>
    </main>
  </div>
</template>
