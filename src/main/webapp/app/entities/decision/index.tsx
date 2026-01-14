import React from 'react';

import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Decision from './decision';
import DecisionDeleteDialog from './decision-delete-dialog';
import DecisionDetail from './decision-detail';
import DecisionUpdate from './decision-update';

const DecisionRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<Decision />} />
    <Route path="new" element={<DecisionUpdate />} />
    <Route path=":id">
      <Route index element={<DecisionDetail />} />
      <Route path="edit" element={<DecisionUpdate />} />
      <Route path="delete" element={<DecisionDeleteDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default DecisionRoutes;
