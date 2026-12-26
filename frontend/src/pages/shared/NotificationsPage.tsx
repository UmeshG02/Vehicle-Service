import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Bell, CheckCheck, ExternalLink } from 'lucide-react';
import { Link } from 'react-router-dom';
import { toast } from 'sonner';
import { api, getApiError } from '../../api/client';
import { EmptyState, PageHeader, SkeletonRows } from '../../components/ui';
import type { ApiResponse, AppNotification, PageResponse } from '../../types';
import { formatDateTime } from '../../utils/format';

export function NotificationsPage() {
  const qc = useQueryClient();

  const { data, isLoading } = useQuery({
    queryKey: ['notifications'],
    queryFn: async () => {
      const res = await api.get<ApiResponse<PageResponse<AppNotification>>>('/notifications?size=50');
      return res.data.data.content;
    },
  });

  const markRead = useMutation({
    mutationFn: (id: number) => api.patch(`/notifications/${id}/read`),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['unread-count'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  const markAll = useMutation({
    mutationFn: () => api.patch('/notifications/read-all'),
    onSuccess: () => {
      toast.success('All notifications marked as read');
      qc.invalidateQueries({ queryKey: ['notifications'] });
      qc.invalidateQueries({ queryKey: ['unread-count'] });
    },
    onError: (err) => toast.error(getApiError(err)),
  });

  return (
    <div>
      <PageHeader
        title="Notifications"
        description="Real-time alerts for appointments, estimates, service updates, billing, and reminders."
        actions={
          <button
            type="button"
            className="btn-secondary"
            onClick={() => markAll.mutate()}
            disabled={markAll.isPending || !data?.some((n) => !n.read)}
          >
            <CheckCheck className="h-4 w-4" /> Mark All Read
          </button>
        }
      />

      {isLoading ? (
        <SkeletonRows rows={5} />
      ) : !data || data.length === 0 ? (
        <EmptyState icon={Bell} title="You're all caught up" description="New alerts and service updates will appear here automatically." />
      ) : (
        <div className="space-y-2.5">
          {data.map((n) => (
            <div
              key={n.id}
              className={`card flex flex-col gap-3 p-4 sm:flex-row sm:items-center sm:justify-between ${
                n.read ? 'opacity-80' : 'border-l-4 border-l-[#2563EB]'
              }`}
            >
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <span className="text-sm font-semibold text-[#0F172A]">{n.title}</span>
                  {!n.read && (
                    <span className="rounded-full bg-blue-100 px-2 py-0.5 text-[10px] font-bold text-[#2563EB]">
                      NEW
                    </span>
                  )}
                </div>
                <p className="mt-0.5 text-sm text-slate-600">{n.message}</p>
                <p className="mt-1 text-xs text-slate-400">{formatDateTime(n.createdAt)}</p>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {n.linkUrl && (
                  <Link to={n.linkUrl} className="btn-secondary py-1.5 text-xs">
                    Open <ExternalLink className="h-3 w-3" />
                  </Link>
                )}
                {!n.read && (
                  <button
                    type="button"
                    className="btn-primary py-1.5 text-xs"
                    onClick={() => markRead.mutate(n.id)}
                  >
                    Mark Read
                  </button>
                )}
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
