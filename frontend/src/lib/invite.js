// 초대 링크로 들어온 토큰은 가입·로그인을 오가고 새로고침해도 남도록 sessionStorage에 둔다(F2-3).
// 로그인용 액세스 토큰과는 다른 값이다.
const KEY = "teamplan.inviteToken";

export function getPendingInvite() {
  return window.sessionStorage.getItem(KEY);
}

export function setPendingInvite(token) {
  window.sessionStorage.setItem(KEY, token);
}

export function clearPendingInvite() {
  window.sessionStorage.removeItem(KEY);
}

// 다음 화면에서 한 번 보여줄 내용. 화면 이동 사이에만 필요해 메모리에 둔다.
let flash = null; // { notice?: string, openInvite?: boolean }

export function getFlash() {
  return flash;
}

export function setFlash(value) {
  flash = value;
}

export function clearFlash() {
  flash = null;
}
