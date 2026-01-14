import React from 'react';

import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Customer from './customer';
import Decision from './decision';
import InstallmentPlan from './installment-plan';
import Issue from './issue';
import Shipping from './shipping';
import StatusHistory from './status-history';
import Subscription from './subscription';
import Transaction from './transaction';
/* jhipster-needle-add-route-import - JHipster will add routes here */

export default () => {
  return (
    <div>
      <ErrorBoundaryRoutes>
        {/* prettier-ignore */}
        <Route path="/customer/*" element={<Customer />} />
        <Route path="/transaction/*" element={<Transaction />} />
        <Route path="/shipping/*" element={<Shipping />} />
        <Route path="/subscription/*" element={<Subscription />} />
        <Route path="/issue/*" element={<Issue />} />
        <Route path="/installment-plan/*" element={<InstallmentPlan />} />
        <Route path="/status-history/*" element={<StatusHistory />} />
        <Route path="/decision/*" element={<Decision />} />
        {/* jhipster-needle-add-route-path - JHipster will add routes here */}
      </ErrorBoundaryRoutes>
    </div>
  );
};
