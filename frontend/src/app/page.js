import { redirect } from "next/navigation";

// 로그인과 내 팀 목록이 생기기 전까지는 개발용 팀(1)의 보드로 보낸다.
export default function HomePage() {
  redirect("/teams/1/board");
}
