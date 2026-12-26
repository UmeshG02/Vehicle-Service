import { useState } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Car, Loader2, Shield, UserCheck, Wrench, ClipboardList } from 'lucide-react';
import { toast } from 'sonner';
import { useAuth, roleHomePath } from '../../context/AuthContext';
import { getApiError } from '../../api/client';
import type { Role } from '../../types';

const loginSchema = z.object({
  email: z.string().email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

type LoginForm = z.infer<typeof loginSchema>;

const ROLE_TABS: { role: Role; label: string; icon: typeof Car; demoEmail: string }[] = [
  { role: 'CUSTOMER', label: 'Customer', icon: Car, demoEmail: 'customer@autocare360.example' },
  { role: 'SERVICE_ADVISOR', label: 'Service Advisor', icon: ClipboardList, demoEmail: 'advisor@autocare360.example' },
  { role: 'MECHANIC', label: 'Mechanic', icon: Wrench, demoEmail: 'mechanic@autocare360.example' },
  { role: 'ADMIN', label: 'Admin', icon: Shield, demoEmail: 'admin@autocare360.example' },
];

export function LoginPage() {
  const [params] = useSearchParams();
  const initialRole = (params.get('role') as Role) || 'CUSTOMER';
  const validInitial = ROLE_TABS.some((t) => t.role === initialRole) ? initialRole : 'CUSTOMER';
  const [selectedRole, setSelectedRole] = useState<Role>(validInitial);
  const { login } = useAuth();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    setValue,
    formState: { errors, isSubmitting },
  } = useForm<LoginForm>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (values: LoginForm) => {
    try {
      const user = await login(values.email, values.password, selectedRole);
      toast.success(`Welcome back, ${user.fullName}`);
      navigate(roleHomePath(user.role), { replace: true });
    } catch (err) {
      toast.error(getApiError(err, 'Invalid credentials'));
    }
  };

  const activeTab = ROLE_TABS.find((t) => t.role === selectedRole)!;

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-[#F8FAFC] px-4 py-10">
      <Link to="/" className="mb-6 flex items-center gap-2.5">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#0F172A] text-white">
          <Car className="h-5 w-5" />
        </div>
        <span className="text-xl font-extrabold tracking-tight text-[#0F172A]">
          AutoCare<span className="text-[#2563EB]">360</span>
        </span>
      </Link>

      <div className="card w-full max-w-md p-6 sm:p-8 shadow-md">
        <h1 className="text-xl font-bold text-[#0F172A]">Sign in to your portal</h1>
        <p className="mt-1 text-sm text-slate-500">Select your role to continue to AutoCare360.</p>

        {/* Role entry tabs */}
        <div className="mt-5 grid grid-cols-2 gap-2">
          {ROLE_TABS.map((tab) => {
            const Icon = tab.icon;
            const active = selectedRole === tab.role;
            return (
              <button
                key={tab.role}
                type="button"
                onClick={() => setSelectedRole(tab.role)}
                className={`flex items-center gap-2 rounded-lg border px-3 py-2 text-xs font-semibold transition ${
                  active
                    ? 'border-[#2563EB] bg-blue-50 text-[#2563EB]'
                    : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                }`}
              >
                <Icon className="h-4 w-4 shrink-0" />
                {tab.label}
              </button>
            );
          })}
        </div>

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
          <div>
            <label className="label" htmlFor="email">Email Address</label>
            <input
              id="email"
              type="email"
              autoComplete="email"
              className="input"
              placeholder={activeTab.demoEmail}
              {...register('email')}
            />
            {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
          </div>

          <div>
            <label className="label" htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete="current-password"
              className="input"
              placeholder="••••••••"
              {...register('password')}
            />
            {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
          </div>

          <button type="submit" disabled={isSubmitting} className="btn-primary w-full py-2.5">
            {isSubmitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <UserCheck className="h-4 w-4" />}
            Sign In as {activeTab.label}
          </button>
        </form>

        <div className="mt-5 rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs text-slate-600">
          <div className="flex items-center justify-between gap-2">
            <span>Dev account email: <code className="font-mono text-[#0F172A]">{activeTab.demoEmail}</code></span>
            <button
              type="button"
              onClick={() => setValue('email', activeTab.demoEmail)}
              className="font-semibold text-[#2563EB] hover:underline shrink-0"
            >
              Fill
            </button>
          </div>
          <p className="mt-1 text-[11px] text-slate-500">
            Staff accounts are provisioned by administrators. Refer to README for local dev credentials.
          </p>
        </div>

        <p className="mt-5 text-center text-sm text-slate-600">
          New customer?{' '}
          <Link to="/register" className="font-semibold text-[#2563EB] hover:underline">
            Create an account
          </Link>
        </p>
      </div>
    </div>
  );
}
