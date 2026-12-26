import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { Car, Loader2 } from 'lucide-react';
import { toast } from 'sonner';
import { useAuth } from '../../context/AuthContext';
import { getApiError } from '../../api/client';

const registerSchema = z
  .object({
    fullName: z.string().min(2, 'Full name is required'),
    email: z.string().email('Valid email required'),
    mobileNumber: z.string().regex(/^[+]?[0-9\s-]{7,20}$/, 'Enter a valid mobile number'),
    password: z.string().min(8, 'Password must be at least 8 characters'),
    confirmPassword: z.string().min(1, 'Confirm your password'),
    termsAccepted: z.boolean().refine((v) => v === true, 'You must accept the terms and conditions'),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

type RegisterForm = z.infer<typeof registerSchema>;

export function RegisterPage() {
  const { register: registerCustomer } = useAuth();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterForm>({
    resolver: zodResolver(registerSchema),
    defaultValues: { termsAccepted: false },
  });

  const onSubmit = async (values: RegisterForm) => {
    try {
      await registerCustomer(values);
      toast.success('Account created! Welcome to AutoCare360.');
      navigate('/customer', { replace: true });
    } catch (err) {
      toast.error(getApiError(err, 'Registration failed'));
    }
  };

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
        <h1 className="text-xl font-bold text-[#0F172A]">Create Customer Account</h1>
        <p className="mt-1 text-sm text-slate-500">
          Register vehicles, book appointments, and track your service live.
        </p>

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
          <div>
            <label className="label" htmlFor="fullName">Full Name</label>
            <input id="fullName" className="input" placeholder="Ananya Iyer" {...register('fullName')} />
            {errors.fullName && <p className="mt-1 text-xs text-red-600">{errors.fullName.message}</p>}
          </div>

          <div>
            <label className="label" htmlFor="email">Email Address</label>
            <input id="email" type="email" className="input" placeholder="you@example.com" {...register('email')} />
            {errors.email && <p className="mt-1 text-xs text-red-600">{errors.email.message}</p>}
          </div>

          <div>
            <label className="label" htmlFor="mobileNumber">Mobile Number</label>
            <input id="mobileNumber" className="input" placeholder="+91 9876543210" {...register('mobileNumber')} />
            {errors.mobileNumber && <p className="mt-1 text-xs text-red-600">{errors.mobileNumber.message}</p>}
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div>
              <label className="label" htmlFor="password">Password</label>
              <input id="password" type="password" className="input" placeholder="Min 8 chars" {...register('password')} />
              {errors.password && <p className="mt-1 text-xs text-red-600">{errors.password.message}</p>}
            </div>
            <div>
              <label className="label" htmlFor="confirmPassword">Confirm Password</label>
              <input id="confirmPassword" type="password" className="input" placeholder="Repeat password" {...register('confirmPassword')} />
              {errors.confirmPassword && <p className="mt-1 text-xs text-red-600">{errors.confirmPassword.message}</p>}
            </div>
          </div>

          <label className="flex items-start gap-2 text-xs text-slate-600 cursor-pointer">
            <input type="checkbox" className="mt-0.5 rounded border-slate-300" {...register('termsAccepted')} />
            <span>
              I accept the AutoCare360 terms and conditions and understand that this account grants customer access only.
            </span>
          </label>
          {errors.termsAccepted && <p className="text-xs text-red-600">{errors.termsAccepted.message}</p>}

          <button type="submit" disabled={isSubmitting} className="btn-primary w-full py-2.5">
            {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
            Create Account
          </button>
        </form>

        <p className="mt-5 text-center text-sm text-slate-600">
          Already registered?{' '}
          <Link to="/login" className="font-semibold text-[#2563EB] hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
