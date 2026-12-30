import Link from "next/link";
import ProfileMenu from "@/features/auth/components/ProfileMenu";

export default function Topbar() {
  return (
    <header className="topbar">
      <Link href="/teams" className="brand">
        팀플랜
      </Link>
      <span className="spacer" />
      <ProfileMenu />
    </header>
  );
}
