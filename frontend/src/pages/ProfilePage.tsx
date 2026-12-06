import { ShieldCheck, UserRound } from "lucide-react";
import type { CurrentUser } from "../types";
import { roleLabel } from "../utils/labels";

interface ProfilePageProps {
  user: CurrentUser;
}

export function ProfilePage({ user }: ProfilePageProps) {
  return (
    <section className="page-stack">
      <header className="page-header">
        <div>
          <h1>Профиль</h1>
          <p>{user.email}</p>
        </div>
      </header>

      <div className="profile-grid">
        <section className="panel">
          <div className="panel-title">
            <UserRound size={18} />
            <h2>Пользователь</h2>
          </div>
          <dl className="details-list">
            <div>
              <dt>ФИО</dt>
              <dd>{user.fullName}</dd>
            </div>
            <div>
              <dt>Email</dt>
              <dd>{user.email}</dd>
            </div>
          </dl>
        </section>

        <section className="panel">
          <div className="panel-title">
            <ShieldCheck size={18} />
            <h2>Роли</h2>
          </div>
          <div className="chip-row">
            {user.roles.map((role) => (
              <span key={role} className="chip">
                {roleLabel(role)}
              </span>
            ))}
          </div>
        </section>
      </div>
    </section>
  );
}
