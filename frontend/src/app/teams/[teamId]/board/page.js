import TaskBoard from "@/features/tasks/components/TaskBoard";

export default async function BoardPage({ params }) {
  const { teamId } = await params;
  return <TaskBoard teamId={teamId} />;
}
