// 백엔드 호출은 여기 한 곳을 거친다. 실패는 모두 ApiError로 던진다.
import { clearToken, getToken } from "@/lib/token";

const BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL;
const TIMEOUT_MS = 10000;

export class ApiError extends Error {
  // unknownResult: 서버가 요청을 처리했는지 알 수 없는 경우 (연결 끊김, 시간 초과, 5xx, 깨진 응답)
  constructor(message, { code = null, fieldErrors = [], teamsToDelete = [], unknownResult = false } = {}) {
    super(message);
    this.code = code;
    this.fieldErrors = fieldErrors;
    this.teamsToDelete = teamsToDelete;
    this.unknownResult = unknownResult;
  }
}

export async function request(path, options = {}) {
  if (!BASE_URL) {
    throw new ApiError("API 주소(NEXT_PUBLIC_API_BASE_URL)가 설정되지 않았습니다.");
  }

  // 인증이 필요 없는 API(가입·로그인·초대 확인)에는 토큰을 보내지 않는다. 만료된 토큰이 함께 가면 서버가 401로 거부한다.
  const isPublic = path.startsWith("/api/auth/") || (path.startsWith("/api/invites/") && !path.endsWith("/join"));
  const headers = { ...options.headers };
  const token = isPublic ? null : getToken();
  if (token) headers.Authorization = `Bearer ${token}`;

  let response;
  let body = null;
  try {
    response = await fetch(BASE_URL.replace(/\/$/, "") + path, {
      cache: "no-store",
      signal: AbortSignal.timeout(TIMEOUT_MS),
      ...options,
      headers,
    });
    // 204는 본문이 없는 정상 응답이다.
    if (response.status === 204) return null;
    body = await response.json();
  } catch {
    if (!response) {
      throw new ApiError("서버에 연결할 수 없습니다. 잠시 후 다시 시도해 주세요.", { unknownResult: true });
    }
  }

  if (!response.ok) {
    if (body?.code === "UNAUTHENTICATED") {
      clearToken();
      window.location.replace("/login");
    }
    throw new ApiError(body?.message || "요청을 처리하지 못했습니다.", {
      code: body?.code,
      fieldErrors: body?.fieldErrors || [],
      teamsToDelete: body?.teamsToDelete || [],
      unknownResult: response.status >= 500,
    });
  }
  if (body === null) {
    throw new ApiError("서버 응답을 읽지 못했습니다.", { unknownResult: true });
  }
  return body;
}
