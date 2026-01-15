import React, { useEffect, useState } from 'react';
import { JhiItemCount, JhiPagination, TextFormat, getPaginationState } from 'react-jhipster';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { Button, Table } from 'reactstrap';

import { faSort, faSortDown, faSortUp } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { APP_DATE_FORMAT } from 'app/config/constants';
import { useAppDispatch, useAppSelector } from 'app/config/store';
import { overridePaginationStateWithQueryParams } from 'app/shared/util/entity-utils';
import { ASC, DESC, ITEMS_PER_PAGE, SORT } from 'app/shared/util/pagination.constants';

import { getEntities, publishToKafka } from './issue.reducer';

export const Issue = () => {
  const dispatch = useAppDispatch();

  const pageLocation = useLocation();
  const navigate = useNavigate();

  const [paginationState, setPaginationState] = useState(
    overridePaginationStateWithQueryParams(getPaginationState(pageLocation, ITEMS_PER_PAGE, 'id'), pageLocation.search),
  );

  const issueList = useAppSelector(state => state.issue.entities);
  const loading = useAppSelector(state => state.issue.loading);
  const totalItems = useAppSelector(state => state.issue.totalItems);

  const getAllEntities = () => {
    dispatch(
      getEntities({
        page: paginationState.activePage - 1,
        size: paginationState.itemsPerPage,
        sort: `${paginationState.sort},${paginationState.order}`,
      }),
    );
  };

  const sortEntities = () => {
    getAllEntities();
    const endURL = `?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`;
    if (pageLocation.search !== endURL) {
      navigate(`${pageLocation.pathname}${endURL}`);
    }
  };

  useEffect(() => {
    sortEntities();
  }, [paginationState.activePage, paginationState.order, paginationState.sort]);

  useEffect(() => {
    const params = new URLSearchParams(pageLocation.search);
    const page = params.get('page');
    const sort = params.get(SORT);
    if (page && sort) {
      const sortSplit = sort.split(',');
      setPaginationState({
        ...paginationState,
        activePage: +page,
        sort: sortSplit[0],
        order: sortSplit[1],
      });
    }
  }, [pageLocation.search]);

  const sort = p => () => {
    setPaginationState({
      ...paginationState,
      order: paginationState.order === ASC ? DESC : ASC,
      sort: p,
    });
  };

  const handlePagination = currentPage =>
    setPaginationState({
      ...paginationState,
      activePage: currentPage,
    });

  const handleSyncList = () => {
    sortEntities();
  };

  const handlePublishToKafka = (id: number) => () => {
    dispatch(publishToKafka(id));
  };

  const getSortIconByFieldName = (fieldName: string) => {
    const sortFieldName = paginationState.sort;
    const order = paginationState.order;
    if (sortFieldName !== fieldName) {
      return faSort;
    }
    return order === ASC ? faSortUp : faSortDown;
  };

  return (
    <div>
      <h2 id="issue-heading" data-cy="IssueHeading">
        Issues
        <div className="d-flex justify-content-end">
          <Button className="me-2" color="info" onClick={handleSyncList} disabled={loading}>
            <FontAwesomeIcon icon="sync" spin={loading} /> Refresh list
          </Button>
          <Link to="/issue/new" className="btn btn-primary jh-create-entity" id="jh-create-entity" data-cy="entityCreateButton">
            <FontAwesomeIcon icon="plus" />
            &nbsp; Create a new Issue
          </Link>
        </div>
      </h2>
      <div className="table-responsive">
        {issueList?.length > 0 ? (
          <Table responsive>
            <thead>
              <tr>
                <th className="hand" onClick={sort('id')}>
                  ID <FontAwesomeIcon icon={getSortIconByFieldName('id')} />
                </th>
                <th className="hand" onClick={sort('externalId')}>
                  External Id <FontAwesomeIcon icon={getSortIconByFieldName('externalId')} />
                </th>
                <th className="hand" onClick={sort('type')}>
                  Type <FontAwesomeIcon icon={getSortIconByFieldName('type')} />
                </th>
                <th className="hand" onClick={sort('status')}>
                  Status <FontAwesomeIcon icon={getSortIconByFieldName('status')} />
                </th>
                <th className="hand" onClick={sort('priority')}>
                  Priority <FontAwesomeIcon icon={getSortIconByFieldName('priority')} />
                </th>
                <th className="hand" onClick={sort('amount')}>
                  Amount <FontAwesomeIcon icon={getSortIconByFieldName('amount')} />
                </th>
                <th className="hand" onClick={sort('merchant')}>
                  Merchant <FontAwesomeIcon icon={getSortIconByFieldName('merchant')} />
                </th>
                <th className="hand" onClick={sort('errorCode')}>
                  Error Code <FontAwesomeIcon icon={getSortIconByFieldName('errorCode')} />
                </th>
                <th className="hand" onClick={sort('autoRetryCount')}>
                  Auto Retry Count <FontAwesomeIcon icon={getSortIconByFieldName('autoRetryCount')} />
                </th>
                <th className="hand" onClick={sort('isRecurring')}>
                  Is Recurring <FontAwesomeIcon icon={getSortIconByFieldName('isRecurring')} />
                </th>
                <th className="hand" onClick={sort('installmentNumber')}>
                  Installment Number <FontAwesomeIcon icon={getSortIconByFieldName('installmentNumber')} />
                </th>
                <th className="hand" onClick={sort('installmentsTotal')}>
                  Installments Total <FontAwesomeIcon icon={getSortIconByFieldName('installmentsTotal')} />
                </th>
                <th className="hand" onClick={sort('amountDue')}>
                  Amount Due <FontAwesomeIcon icon={getSortIconByFieldName('amountDue')} />
                </th>
                <th className="hand" onClick={sort('daysOverdue')}>
                  Days Overdue <FontAwesomeIcon icon={getSortIconByFieldName('daysOverdue')} />
                </th>
                <th className="hand" onClick={sort('reason')}>
                  Reason <FontAwesomeIcon icon={getSortIconByFieldName('reason')} />
                </th>
                <th className="hand" onClick={sort('daysSincePurchase')}>
                  Days Since Purchase <FontAwesomeIcon icon={getSortIconByFieldName('daysSincePurchase')} />
                </th>
                <th className="hand" onClick={sort('isInstallmentPlan')}>
                  Is Installment Plan <FontAwesomeIcon icon={getSortIconByFieldName('isInstallmentPlan')} />
                </th>
                <th className="hand" onClick={sort('installmentsPaid')}>
                  Installments Paid <FontAwesomeIcon icon={getSortIconByFieldName('installmentsPaid')} />
                </th>
                <th className="hand" onClick={sort('aiRecommendation')}>
                  Ai Recommendation <FontAwesomeIcon icon={getSortIconByFieldName('aiRecommendation')} />
                </th>
                <th className="hand" onClick={sort('aiConfidence')}>
                  Ai Confidence <FontAwesomeIcon icon={getSortIconByFieldName('aiConfidence')} />
                </th>
                <th className="hand" onClick={sort('aiReasoning')} style={{ minWidth: '400px', maxWidth: '600px' }}>
                  Ai Reasoning <FontAwesomeIcon icon={getSortIconByFieldName('aiReasoning')} />
                </th>
                <th className="hand" onClick={sort('createdAt')}>
                  Created At <FontAwesomeIcon icon={getSortIconByFieldName('createdAt')} />
                </th>
                <th className="hand" onClick={sort('updatedAt')}>
                  Updated At <FontAwesomeIcon icon={getSortIconByFieldName('updatedAt')} />
                </th>
                <th>
                  Decision <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  Customer <FontAwesomeIcon icon="sort" />
                </th>
                <th>
                  Transaction <FontAwesomeIcon icon="sort" />
                </th>
                <th />
              </tr>
            </thead>
            <tbody>
              {issueList.map(issue => (
                <tr key={`entity-${issue.id}`} data-cy="entityTable">
                  <td>
                    <Button tag={Link} to={`/issue/${issue.id}`} color="link" size="sm">
                      {issue.id}
                    </Button>
                  </td>
                  <td>{issue.externalId}</td>
                  <td>{issue.type}</td>
                  <td>{issue.status}</td>
                  <td>{issue.priority}</td>
                  <td>{issue.amount}</td>
                  <td>{issue.merchant}</td>
                  <td>{issue.errorCode}</td>
                  <td>{issue.autoRetryCount}</td>
                  <td>{issue.isRecurring ? 'true' : 'false'}</td>
                  <td>{issue.installmentNumber}</td>
                  <td>{issue.installmentsTotal}</td>
                  <td>{issue.amountDue}</td>
                  <td>{issue.daysOverdue}</td>
                  <td>{issue.reason}</td>
                  <td>{issue.daysSincePurchase}</td>
                  <td>{issue.isInstallmentPlan ? 'true' : 'false'}</td>
                  <td>{issue.installmentsPaid}</td>
                  <td>{issue.aiRecommendation}</td>
                  <td>{issue.aiConfidence}</td>
                  <td style={{ minWidth: '400px', maxWidth: '600px', whiteSpace: 'normal', wordWrap: 'break-word' }}>
                    {issue.aiReasoning}
                  </td>
                  <td>{issue.createdAt ? <TextFormat type="date" value={issue.createdAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{issue.updatedAt ? <TextFormat type="date" value={issue.updatedAt} format={APP_DATE_FORMAT} /> : null}</td>
                  <td>{issue.decision ? <Link to={`/decision/${issue.decision.id}`}>{issue.decision.id}</Link> : ''}</td>
                  <td>{issue.customer ? <Link to={`/customer/${issue.customer.id}`}>{issue.customer.id}</Link> : ''}</td>
                  <td>{issue.transaction ? <Link to={`/transaction/${issue.transaction.id}`}>{issue.transaction.id}</Link> : ''}</td>
                  <td className="text-end">
                    <div className="btn-group flex-btn-group-container">
                      <Button tag={Link} to={`/issue/${issue.id}`} color="info" size="sm" data-cy="entityDetailsButton">
                        <FontAwesomeIcon icon="eye" /> <span className="d-none d-md-inline">View</span>
                      </Button>
                      <Button
                        tag={Link}
                        to={`/issue/${issue.id}/edit?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`}
                        color="primary"
                        size="sm"
                        data-cy="entityEditButton"
                      >
                        <FontAwesomeIcon icon="pencil-alt" /> <span className="d-none d-md-inline">Edit</span>
                      </Button>
                      <Button onClick={handlePublishToKafka(issue.id)} color="success" size="sm" data-cy="entityPublishButton">
                        <FontAwesomeIcon icon="paper-plane" /> <span className="d-none d-md-inline">Send to AI</span>
                      </Button>
                      {issue.status === 'HUMAN_REVIEW_REQUIRED' &&
                        (!issue.decision || (issue.decision && !issue.decision.isHumanOverride)) && (
                          <Button tag={Link} to={`/issue/${issue.id}/review`} color="warning" size="sm" data-cy="entityReviewButton">
                            <FontAwesomeIcon icon="clipboard-check" />
                            <span className="d-none d-md-inline">{issue.decision ? 'Override' : 'Review'}</span>
                          </Button>
                        )}
                      <Button
                        onClick={() =>
                          (window.location.href = `/issue/${issue.id}/delete?page=${paginationState.activePage}&sort=${paginationState.sort},${paginationState.order}`)
                        }
                        color="danger"
                        size="sm"
                        data-cy="entityDeleteButton"
                      >
                        <FontAwesomeIcon icon="trash" /> <span className="d-none d-md-inline">delete</span>
                      </Button>
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </Table>
        ) : (
          !loading && <div className="alert alert-warning">No Issues found</div>
        )}
      </div>
      {totalItems ? (
        <div className={issueList && issueList.length > 0 ? '' : 'd-none'}>
          <div className="justify-content-center d-flex">
            <JhiItemCount page={paginationState.activePage} total={totalItems} itemsPerPage={paginationState.itemsPerPage} />
          </div>
          <div className="justify-content-center d-flex">
            <JhiPagination
              activePage={paginationState.activePage}
              onSelect={handlePagination}
              maxButtons={5}
              itemsPerPage={paginationState.itemsPerPage}
              totalItems={totalItems}
            />
          </div>
        </div>
      ) : (
        ''
      )}
    </div>
  );
};

export default Issue;
