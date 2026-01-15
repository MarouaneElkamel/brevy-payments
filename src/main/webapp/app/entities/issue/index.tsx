import React from 'react';

import { Route } from 'react-router';

import ErrorBoundaryRoutes from 'app/shared/error/error-boundary-routes';

import Issue from './issue';
import IssueDeleteDialog from './issue-delete-dialog';
import IssueDetail from './issue-detail';
import IssueReviewDialog from './issue-review-dialog';
import IssueUpdate from './issue-update';

const IssueRoutes = () => (
  <ErrorBoundaryRoutes>
    <Route index element={<Issue />} />
    <Route path="new" element={<IssueUpdate />} />
    <Route path=":id">
      <Route index element={<IssueDetail />} />
      <Route path="edit" element={<IssueUpdate />} />
      <Route path="delete" element={<IssueDeleteDialog />} />
      <Route path="review" element={<IssueReviewDialog />} />
    </Route>
  </ErrorBoundaryRoutes>
);

export default IssueRoutes;
