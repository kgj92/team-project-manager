// 액세스 토큰은 localStorage에 둔다. 새로고침·새 탭·브라우저 재시작에도 로그인이 유지되고,
// 로그아웃하거나 서버가 401을 주면 지운다. 쿠키는 쓰지 않는다.
const KEY = "teamplan.accessToken";

export function getToken() {
  return window.localStorage.getItem(KEY);
}

export function setToken(token) {
  window.localStorage.setItem(KEY, token);
}

export function clearToken() {
  window.localStorage.removeItem(KEY);
}
