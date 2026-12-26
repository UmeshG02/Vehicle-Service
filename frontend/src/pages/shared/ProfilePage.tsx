import { useForm } from 'react-hook-form';
import { z } from 'zod';
import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { Loader2, Lock, Save, User } from 'lucide-react';
import { toast } from 'sonner';
import { useNavigate } from 'react-router-dom';
import { api, getApiError } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { PageHeader } from '../../components/ui';
import { humanizeEnum } from '../../utils/format';

const profileSchema = z.object({
  fullName: z.string().min(2),
  mobileNumber: z.string().min(7),
  address: z.string().optional(),
});

const pwSchema = z
  .object({
    currentPassword: z.string().min(1),
    newPassword: z.string().min(8, 'Minimum 8 characters'),
    confirmPassword: z.string().min(1),
  })
  .refine((d) => d.newPassword === d.confirmPassword, {
    message: 'Passwords do not match',
    path: ['confirmPassword'],
  });

export function ProfilePage() {
  const { user, refreshUser, logout } = useAuth();
  const navigate = useNavigate();

  const profileForm = useForm({
    resolver: zodResolver(profileSchema),
    values: {
      fullName: user?.fullName || '',
      mobileNumber: user?.mobileNumber || '',
      address: user?.address || '',
    },
  });

  const pwForm = useForm({
    resolver: zodResolver(pwSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
  });

  const updateProfile = useMutation({
    mutationFn: (data: z.infer<typeof profileSchema>) => api.put('/users/me', data),
    onSuccess: async () => {
      await refreshUser();
      toast.success('Profile updated');
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const changePassword = useMutation({
    mutationFn: (data: z.infer<typeof pwSchema>) => api.patch('/auth/change-password', data),
    onSuccess: async () => {
      toast.success('Password changed. Please log in again.');
      await logout();
      navigate('/login');
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const toggleAvailability = useMutation({
    mutationFn: (available: boolean) =>
      api.patch(`/mechanics/${user?.mechanicProfile?.id}/availability`, { available }),
    onSuccess: async () => {
      await refreshUser();
      toast.success('Availability updated');
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader title="My Profile" description="Manage your personal information, password, and account settings." />

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-6">
          <div className="mb-4 flex items-center gap-2 text-base font-bold text-[#0F172A]">
            <User className="h-5 w-5 text-[#2563EB]" /> Profile Details
          </div>
          <div className="mb-4 rounded-lg bg-slate-50 p-3 text-xs text-slate-600">
            <p><strong>Email:</strong> {user?.email}</p>
            <p className="mt-1"><strong>Role:</strong> {humanizeEnum(user?.role)}</p>
            {user?.mechanicProfile && (
              <div className="mt-2 border-t border-slate-200 pt-2 space-y-1">
                <p><strong>Employee ID:</strong> {user.mechanicProfile.employeeId}</p>
                <p><strong>Specialization:</strong> {humanizeEnum(user.mechanicProfile.specialization)}</p>
                <p><strong>Experience:</strong> {user.mechanicProfile.experienceYears} years</p>
                <div className="flex items-center justify-between pt-2">
                  <span className="font-semibold text-[#0F172A]">Workshop Availability</span>
                  <button
                    type="button"
                    onClick={() => toggleAvailability.mutate(!user.mechanicProfile!.available)}
                    className={user.mechanicProfile.available ? 'btn-primary py-1 text-xs' : 'btn-secondary py-1 text-xs'}
                  >
                    {user.mechanicProfile.available ? 'Available' : 'Unavailable'}
                  </button>
                </div>
              </div>
            )}
          </div>
          <form onSubmit={profileForm.handleSubmit((v) => updateProfile.mutate(v))} className="space-y-4">
            <div>
              <label className="label">Full Name</label>
              <input className="input" {...profileForm.register('fullName')} />
            </div>
            <div>
              <label className="label">Mobile Number</label>
              <input className="input" {...profileForm.register('mobileNumber')} />
            </div>
            <div>
              <label className="label">Address</label>
              <input className="input" {...profileForm.register('address')} />
            </div>
            <button type="submit" disabled={updateProfile.isPending} className="btn-primary">
              {updateProfile.isPending ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
              Save Changes
            </button>
          </form>
        </div>

        <div className="card p-6">
          <div className="mb-4 flex items-center gap-2 text-base font-bold text-[#0F172A]">
            <Lock className="h-5 w-5 text-[#2563EB]" /> Change Password
          </div>
          <form onSubmit={pwForm.handleSubmit((v) => changePassword.mutate(v))} className="space-y-4">
            <div>
              <label className="label">Current Password</label>
              <input type="password" className="input" {...pwForm.register('currentPassword')} />
            </div>
            <div>
              <label className="label">New Password</label>
              <input type="password" className="input" {...pwForm.register('newPassword')} />
              {pwForm.formState.errors.newPassword && (
                <p className="mt-1 text-xs text-red-600">{pwForm.formState.errors.newPassword.message}</p>
              )}
            </div>
            <div>
              <label className="label">Confirm New Password</label>
              <input type="password" className="input" {...pwForm.register('confirmPassword')} />
              {pwForm.formState.errors.confirmPassword && (
                <p className="mt-1 text-xs text-red-600">{pwForm.formState.errors.confirmPassword.message}</p>
              )}
            </div>
            <button type="submit" disabled={changePassword.isPending} className="btn-primary">
              {changePassword.isPending && <Loader2 className="h-4 w-4 animate-spin" />}
              Update Password
            </button>
          </form>
        </div>
      </div>
    </div>
  );
}
