export type Role = "TEACHER" | "REGISTRAR" | "STUDENT" | "AUDITOR" | "SYS_ADMIN";

export interface UserSession {
  id: number;
  token: string;
  username: string;
  displayName: string;
  userNo: string;
  role: Role;
}

export interface AccountView {
  id: number;
  username: string;
  displayName: string;
  userNo: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface RegisterResponse {
  account: AccountView;
  canLogin: boolean;
  message: string;
}

export interface CourseOffering {
  id: number;
  courseCode: string;
  courseName: string;
  termCode: string;
  teacherUsername: string;
  credits: number;
}

export interface GradeSubmission {
  id: number;
  courseOfferingId: number;
  courseCode: string;
  courseName: string;
  termCode: string;
  studentNo: string;
  studentName: string;
  rawScore: number;
  finalGrade: string;
  gradePoint: number;
  remark: string | null;
  submittedBy: string;
  approvedBy: string | null;
  approvalStatus: string;
  chainStatus: string;
  txHash: string | null;
  blockNo: number | null;
  digestHex: string;
  createdAt: string;
  approvedAt: string | null;
}

export interface Credential {
  id: number;
  recordId: string;
  submissionId: number;
  credentialType: string;
  studentMasked: string;
  studentName: string;
  courseName: string;
  termCode: string;
  credentialJson: string;
  digestHex: string;
  studentIdHash: string;
  courseKey: string;
  supersedesRecordId: string | null;
  supersededByRecordId: string | null;
  recordStatus: string;
  chainStatus: string;
  txHash: string | null;
  blockNo: number | null;
  issuedAt: string;
  revokedAt: string | null;
}

export interface VerifyResponse {
  valid: boolean;
  resultCode: string;
  recordStatus: string;
  chainStatus: string;
  digestHex: string;
  digestMatched: boolean;
  chainAccepted: boolean;
  txHash: string | null;
  blockNo: number | null;
  supersedesRecordId: string | null;
  chainSupersedesRecordId: string | null;
  chainIssuer: string;
  metadataUri: string;
  chainMode: string;
  chainId: string;
  rpcUrl: string;
  contractAddress: string;
  message: string;
}

export interface AuditLog {
  id: number;
  actor: string;
  action: string;
  targetType: string;
  targetId: string;
  resultCode: string;
  detail: string;
  createdAt: string;
}

export interface VerificationLog {
  id: number;
  recordId: string;
  requestType: string;
  resultCode: string;
  ipAddr: string;
  createdAt: string;
}

export interface SystemOverview {
  generatedAt: string;
  readiness: string;
  readinessMessage: string;
  chainMode: string;
  rpcUrl: string;
  chainId: string;
  contractAddress: string;
  contractConfigured: boolean;
  totalCourses: number;
  totalSubmissions: number;
  submittedSubmissions: number;
  approvedSubmissions: number;
  totalCredentials: number;
  activeCredentials: number;
  revokedCredentials: number;
  supersededCredentials: number;
  totalChainTasks: number;
  failedChainTasks: number;
  totalAuditLogs: number;
  totalVerificationLogs: number;
}
