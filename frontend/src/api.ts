import type {
  AccountView,
  AuditLog,
  CourseOffering,
  Credential,
  GradeSubmission,
  RegisterResponse,
  Role,
  SystemOverview,
  UserSession,
  VerificationLog,
  VerifyResponse
} from "./types";

type ApiEnvelope<T> = {
  code: string;
  message: string;
  data: T;
};

const API_BASE = import.meta.env.VITE_API_BASE ?? "/api";

async function request<T>(path: string, options: RequestInit = {}, token?: string): Promise<T> {
  const headers = new Headers(options.headers);
  headers.set("Content-Type", "application/json");
  if (token) {
    headers.set("Authorization", `Bearer ${token}`);
  }
  const response = await fetch(`${API_BASE}${path}`, { ...options, headers });
  const body = (await response.json()) as ApiEnvelope<T>;
  if (!response.ok || body.code !== "OK") {
    throw new Error(body.message || "请求失败");
  }
  return body.data;
}

export const api = {
  login(username: string, password: string) {
    return request<UserSession>("/auth/login", {
      method: "POST",
      body: JSON.stringify({ username, password })
    });
  },
  register(payload: {
    username: string;
    password: string;
    displayName: string;
    userNo: string;
    role: Role;
  }) {
    return request<RegisterResponse>("/auth/register", {
      method: "POST",
      body: JSON.stringify(payload)
    });
  },
  accounts(token: string) {
    return request<AccountView[]>("/accounts", {}, token);
  },
  authorizeAccount(token: string, id: number) {
    return request<AccountView>(`/accounts/${id}/authorize`, { method: "POST" }, token);
  },
  disableAccount(token: string, id: number) {
    return request<AccountView>(`/accounts/${id}/disable`, { method: "POST" }, token);
  },
  courses(token: string) {
    return request<CourseOffering[]>("/courses", {}, token);
  },
  submissions(token: string) {
    return request<GradeSubmission[]>("/grade-submissions", {}, token);
  },
  createSubmission(token: string, payload: Record<string, unknown>) {
    return request<GradeSubmission>("/grade-submissions", {
      method: "POST",
      body: JSON.stringify(payload)
    }, token);
  },
  approveSubmission(token: string, id: number) {
    return request<GradeSubmission>(`/grade-submissions/${id}/approve`, { method: "POST" }, token);
  },
  credentials(token: string) {
    return request<Credential[]>("/credentials", {}, token);
  },
  issueCredential(token: string, submissionId: number) {
    return request<Credential>("/credentials/issue", {
      method: "POST",
      body: JSON.stringify({
        submissionId,
        credentialType: "COURSE_GRADE",
        templateCode: "GRADE_CERT_V1",
        shareMode: "JSON"
      })
    }, token);
  },
  revokeCredential(token: string, recordId: string, reason: string) {
    return request<Credential>(`/credentials/${recordId}/revoke`, {
      method: "POST",
      body: JSON.stringify({ revokeCode: 1, reason })
    }, token);
  },
  correctCredential(token: string, recordId: string, payload: Record<string, unknown>) {
    return request<Credential>(`/credentials/${recordId}/correct`, {
      method: "POST",
      body: JSON.stringify(payload)
    }, token);
  },
  verify(payload: Record<string, unknown>) {
    return request<VerifyResponse>("/verify", {
      method: "POST",
      body: JSON.stringify(payload)
    });
  },
  auditLogs(token: string) {
    return request<AuditLog[]>("/audit-logs", {}, token);
  },
  verificationLogs(token: string) {
    return request<VerificationLog[]>("/verification-logs", {}, token);
  },
  systemOverview() {
    return request<SystemOverview>("/system/overview");
  }
};
