import { iteration } from "../iteration";
import { KeyRound, LogIn, UserPlus } from "lucide-react";
import { FormEvent, useState } from "react";
import { api, ApiClientError } from "../api/client";
import { StatusMessage } from "../components/StatusMessage";
import type { AuthSession, RegisterRequest } from "../types";
import {
  formatRussianPhone,
  validateEmail,
  validateFullName,
  validatePassword,
  validateRussianPhone
} from "../utils/validation";

interface AuthPageProps {
  onAuthenticated: (session: AuthSession) => void;
}

type AuthMode = "login" | "register";

export function AuthPage({ onAuthenticated }: AuthPageProps) {
  const [mode, setMode] = useState<AuthMode>("login");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [fullName, setFullName] = useState("");
  const [phone, setPhone] = useState("");
  const [department, setDepartment] = useState("");
  const [roleCode, setRoleCode] = useState<RegisterRequest["roleCode"]>("TEACHER");
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<string>();

  const isRegister = mode === "register";
  const emailError = email ? validateEmail(email) : undefined;
  const passwordError = password ? validatePassword(password, isRegister) : undefined;
  const fullNameError = isRegister && fullName ? validateFullName(fullName) : undefined;
  const phoneError = isRegister && phone ? validateRussianPhone(phone) : undefined;
  const canSubmit =
    validateEmail(email) === undefined &&
    validatePassword(password, isRegister) === undefined &&
    (!isRegister || validateFullName(fullName) === undefined) &&
    (!isRegister || validateRussianPhone(phone) === undefined);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (iteration === 2) return;
    if (!canSubmit) {
      setMessage("Исправьте ошибки в форме");
      return;
    }

    setLoading(true);
    setMessage(undefined);

    try {
      const response = isRegister
        ? await api.register({
            email: email.trim(),
            password,
            fullName: fullName.trim().replace(/\s+/g, " "),
            phone: phone.trim() || undefined,
            department: department.trim() || undefined,
            roleCode
          })
        : await api.login({ email: email.trim(), password });

      onAuthenticated({
        accessToken: response.accessToken,
        user: response.user
      });
    } catch (error) {
      setMessage(error instanceof ApiClientError ? error.message : "Не удалось выполнить запрос");
    } finally {
      setLoading(false);
    }
  }

  return (
    <main className="auth-layout">
      <section className="auth-panel">
        <div className="auth-heading">
          <KeyRound size={28} />
          <div>
            <h1>Система парковки</h1>
            <p>Система бронирования парковочных мест</p>
          </div>
        </div>

        <div className="segmented-control" role="tablist" aria-label="Выбор формы">
          <button
            type="button"
            className={mode === "login" ? "segment segment--active" : "segment"}
            onClick={() => setMode("login")}
          >
            <LogIn size={16} />
            <span>Вход</span>
          </button>
          <button
            type="button"
            className={mode === "register" ? "segment segment--active" : "segment"}
            onClick={() => setMode("register")}
          >
            <UserPlus size={16} />
            <span>Регистрация</span>
          </button>
        </div>

        <StatusMessage message={iteration === 2 ? "Макет входа и регистрации. Проверка учётных данных появится в третьей итерации." : undefined} tone="info" />
        {iteration === 2 && <button className="secondary-button" onClick={() => onAuthenticated({accessToken:"",user:{id:"prototype",email:"teacher@example.com",fullName:"Иванов Иван",roles:["TEACHER"]}})}>Открыть макет кабинета</button>}
        <form className="form-grid" onSubmit={handleSubmit}>
          <label>
            <span>Email</span>
            <input
              type="email"
              value={email}
              onChange={(event) => setEmail(event.target.value)}
              aria-invalid={emailError ? "true" : "false"}
              required
              autoComplete="email"
            />
            {emailError && <span className="field-error">{emailError}</span>}
          </label>

          <label>
            <span>Пароль</span>
            <input
              type="password"
              value={password}
              onChange={(event) => setPassword(event.target.value)}
              aria-invalid={passwordError ? "true" : "false"}
              required
              minLength={isRegister ? 8 : undefined}
              autoComplete={isRegister ? "new-password" : "current-password"}
            />
            {passwordError && <span className="field-error">{passwordError}</span>}
          </label>

          {isRegister && (
            <>
              <label>
                <span>ФИО</span>
                <input
                  type="text"
                  value={fullName}
                  onChange={(event) => setFullName(event.target.value)}
                  aria-invalid={fullNameError ? "true" : "false"}
                  required
                  autoComplete="name"
                />
                {fullNameError && <span className="field-error">{fullNameError}</span>}
              </label>

              <label>
                <span>Роль</span>
                <select
                  value={roleCode}
                  onChange={(event) => setRoleCode(event.target.value as RegisterRequest["roleCode"])}
                >
                  <option value="TEACHER">Преподаватель</option>
                  <option value="TECHNICAL_STAFF">Технический работник</option>
                </select>
              </label>

              <label>
                <span>Телефон</span>
                <input
                  type="tel"
                  value={phone}
                  onChange={(event) => setPhone(formatRussianPhone(event.target.value))}
                  aria-invalid={phoneError ? "true" : "false"}
                  placeholder="+7 (999) 123-45-67"
                  autoComplete="tel"
                />
                {phoneError && <span className="field-error">{phoneError}</span>}
              </label>

              <label>
                <span>Подразделение</span>
                <input
                  type="text"
                  value={department}
                  onChange={(event) => setDepartment(event.target.value)}
                />
              </label>
            </>
          )}

          <StatusMessage message={message} tone="error" />

          <button type="submit" className="primary-button" disabled={iteration === 2 || loading || !canSubmit}>
            {isRegister ? <UserPlus size={18} /> : <LogIn size={18} />}
            <span>{loading ? "Отправка..." : isRegister ? "Создать аккаунт" : "Войти"}</span>
          </button>
        </form>
      </section>
    </main>
  );
}
