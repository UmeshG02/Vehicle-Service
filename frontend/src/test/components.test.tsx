import { describe, it, expect } from 'vitest';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { BrowserRouter } from 'react-router-dom';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { formatCurrency, humanizeEnum, statusColorClass } from '../utils/format';
import { AuthProvider } from '../context/AuthContext';
import { LoginPage } from '../pages/auth/LoginPage';
import { ServiceTimeline } from '../components/ServiceTimeline';

describe('Format helpers', () => {
  it('formats INR currency and enum labels cleanly', () => {
    expect(formatCurrency(3658)).toContain('3,658.00');
    expect(humanizeEnum('AWAITING_CUSTOMER_APPROVAL')).toBe('Awaiting Customer Approval');
    expect(statusColorClass('PAID')).toContain('emerald');
    expect(statusColorClass('OVERDUE')).toContain('red');
  });
});

describe('LoginPage role tabs', () => {
  it('switches role tabs and fills dev account email', async () => {
    const qc = new QueryClient({ defaultOptions: { queries: { retry: false } } });
    render(
      <QueryClientProvider client={qc}>
        <AuthProvider>
          <BrowserRouter>
            <LoginPage />
          </BrowserRouter>
        </AuthProvider>
      </QueryClientProvider>
    );

    await userEvent.click(screen.getByRole('button', { name: 'Service Advisor' }));
    expect(screen.getByRole('button', { name: /Sign In as Service Advisor/i })).toBeInTheDocument();
    await userEvent.click(screen.getByRole('button', { name: 'Fill' }));
    expect(screen.getByLabelText(/Email Address/i)).toHaveValue('advisor@autocare360.example');
  });
});

describe('ServiceTimeline', () => {
  it('renders workflow stages and status remarks', () => {
    render(
      <ServiceTimeline
        currentStatus="IN_PROGRESS"
        history={[
          {
            id: 1,
            previousStatus: 'CREATED',
            newStatus: 'IN_PROGRESS',
            updatedByName: 'Vikram Sharma',
            updatedByRole: 'MECHANIC',
            remarks: 'Started engine oil drain on Bay 2',
            createdAt: '2026-12-26T10:00:00Z',
          },
        ]}
      />
    );
    expect(screen.getByText('Started engine oil drain on Bay 2')).toBeInTheDocument();
    expect(screen.getByText(/Vikram Sharma/)).toBeInTheDocument();
  });
});
