import React from 'react';

import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import InstallmentPlan from './installment-plan';
import InstallmentPlanDeleteDialog from './installment-plan-delete-dialog';
import InstallmentPlanDetail from './installment-plan-detail';
import InstallmentPlanUpdate from './installment-plan-update';

const InstallmentPlanRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<InstallmentPlan />} />
    <Route path="new" element={<InstallmentPlanUpdate />} />
    <Route path=":id">
      <Route index element={<InstallmentPlanDetail />} />
      <Route path="edit" element={<InstallmentPlanUpdate />} />
      <Route path="delete" element={<InstallmentPlanDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default InstallmentPlanRoutes;
