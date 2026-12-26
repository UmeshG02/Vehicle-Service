import { CheckCircle2, Circle, Clock } from 'lucide-react';
import type { ServiceRequestStatus, StatusHistory } from '../types';
import { formatDateTime, humanizeEnum } from '../utils/format';

const WORKFLOW_STAGES: ServiceRequestStatus[] = [
  'CREATED',
  'INSPECTION_IN_PROGRESS',
  'AWAITING_CUSTOMER_APPROVAL',
  'APPROVED',
  'ASSIGNED',
  'IN_PROGRESS',
  'SERVICE_COMPLETED',
  'QUALITY_CHECK',
  'READY_FOR_DELIVERY',
  'DELIVERED',
];

export function ServiceTimeline({
  currentStatus,
  history,
}: {
  currentStatus: ServiceRequestStatus;
  history: StatusHistory[];
}) {
  const currentIdx = WORKFLOW_STAGES.indexOf(currentStatus);

  return (
    <div className="space-y-6">
      {/* Stage progress bar */}
      <div className="grid grid-cols-2 gap-2 sm:grid-cols-5">
        {WORKFLOW_STAGES.map((stage, idx) => {
          const isCompleted = currentStatus === 'DELIVERED' || (currentIdx >= 0 && idx < currentIdx);
          const isCurrent = stage === currentStatus;
          return (
            <div
              key={stage}
              className={`rounded-lg border p-2.5 text-xs transition ${
                isCurrent
                  ? 'border-[#2563EB] bg-blue-50 text-[#2563EB] font-semibold'
                  : isCompleted
                  ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                  : 'border-slate-200 bg-slate-50 text-slate-400'
              }`}
            >
              <div className="flex items-center gap-1.5">
                {isCompleted ? (
                  <CheckCircle2 className="h-3.5 w-3.5 shrink-0" />
                ) : isCurrent ? (
                  <Clock className="h-3.5 w-3.5 shrink-0" />
                ) : (
                  <Circle className="h-3.5 w-3.5 shrink-0" />
                )}
                <span className="truncate">{humanizeEnum(stage)}</span>
              </div>
            </div>
          );
        })}
      </div>

      {/* Detailed audit timeline */}
      <div className="space-y-3 border-l-2 border-slate-200 pl-4">
        {history.length === 0 ? (
          <p className="text-sm text-slate-500">No status history recorded yet.</p>
        ) : (
          history.map((h) => (
            <div key={h.id} className="relative">
              <span className="absolute -left-[21px] top-1.5 h-2.5 w-2.5 rounded-full bg-[#2563EB] ring-4 ring-white" />
              <div className="flex flex-wrap items-center justify-between gap-2">
                <span className="text-sm font-semibold text-[#0F172A]">{humanizeEnum(h.newStatus)}</span>
                <span className="text-xs text-slate-500">{formatDateTime(h.createdAt)}</span>
              </div>
              {h.remarks && <p className="mt-0.5 text-xs text-slate-600">{h.remarks}</p>}
              <p className="mt-0.5 text-[11px] text-slate-400">
                Updated by {h.updatedByName} ({humanizeEnum(h.updatedByRole)})
              </p>
            </div>
          ))
        )}
      </div>
    </div>
  );
}
