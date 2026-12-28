const COLORS = ["#0f766e", "#7c3aed", "#c2410c", "#2563eb", "#be185d"];
export const BADGES = { LATE: ["late", "지연"], SOON: ["soon", "임박"] };

export const avatarColor = (userId) => COLORS[(userId - 1) % COLORS.length];

// "2026-12-26" → "12/26". 시간대 계산 없이 서버가 준 날짜를 그대로 쓴다.
export function shortDate(date) {
  const [, month, day] = date.split("-");
  return `${Number(month)}/${Number(day)}`;
}
