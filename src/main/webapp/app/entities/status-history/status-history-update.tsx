import React, { useEffect } from 'react';
import { ValidatedField, ValidatedForm } from 'react-jhipster';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Button, Col, Row } from 'reactstrap';

import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { useAppDispatch, useAppSelector } from 'app/config/store';
import { getEntities as getIssues } from 'app/entities/issue/issue.reducer';
import { IssueStatus } from 'app/shared/model/enumerations/issue-status.model';
import { convertDateTimeFromServer, convertDateTimeToServer, displayDefaultDateTime } from 'app/shared/util/date-utils';

import { createEntity, getEntity, reset, updateEntity } from './status-history.reducer';

export const StatusHistoryUpdate = () => {
  const dispatch = useAppDispatch();

  const navigate = useNavigate();

  const { id } = useParams<'id'>();
  const isNew = id === undefined;

  const issues = useAppSelector(state => state.issue.entities);
  const statusHistoryEntity = useAppSelector(state => state.statusHistory.entity);
  const loading = useAppSelector(state => state.statusHistory.loading);
  const updating = useAppSelector(state => state.statusHistory.updating);
  const updateSuccess = useAppSelector(state => state.statusHistory.updateSuccess);
  const issueStatusValues = Object.keys(IssueStatus);

  const handleClose = () => {
    navigate(`/status-history${location.search}`);
  };

  useEffect(() => {
    if (isNew) {
      dispatch(reset());
    } else {
      dispatch(getEntity(id));
    }

    dispatch(getIssues({}));
  }, []);

  useEffect(() => {
    if (updateSuccess) {
      handleClose();
    }
  }, [updateSuccess]);

  const saveEntity = values => {
    if (values.id !== undefined && typeof values.id !== 'number') {
      values.id = Number(values.id);
    }
    values.changedAt = convertDateTimeToServer(values.changedAt);

    const entity = {
      ...statusHistoryEntity,
      ...values,
      issue: issues.find(it => it.id.toString() === values.issue?.toString()),
    };

    if (isNew) {
      dispatch(createEntity(entity));
    } else {
      dispatch(updateEntity(entity));
    }
  };

  const defaultValues = () =>
    isNew
      ? {
          changedAt: displayDefaultDateTime(),
        }
      : {
          previousStatus: 'PENDING',
          newStatus: 'PENDING',
          ...statusHistoryEntity,
          changedAt: convertDateTimeFromServer(statusHistoryEntity.changedAt),
          issue: statusHistoryEntity?.issue?.id,
        };

  return (
    <div>
      <Row className="justify-content-center">
        <Col md="8">
          <h2 id="brevyPaymentsApp.statusHistory.home.createOrEditLabel" data-cy="StatusHistoryCreateUpdateHeading">
            Create or edit a Status History
          </h2>
        </Col>
      </Row>
      <Row className="justify-content-center">
        <Col md="8">
          {loading ? (
            <p>Loading...</p>
          ) : (
            <ValidatedForm defaultValues={defaultValues()} onSubmit={saveEntity}>
              {!isNew && (
                <ValidatedField
                  name="id"
                  required
                  readOnly
                  id="status-history-id"
                  label="Translation missing for global.field.id"
                  validate={{ required: true }}
                />
              )}
              <ValidatedField
                label="Previous Status"
                id="status-history-previousStatus"
                name="previousStatus"
                data-cy="previousStatus"
                type="select"
              >
                {issueStatusValues.map(issueStatus => (
                  <option value={issueStatus} key={issueStatus}>
                    {issueStatus}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField label="New Status" id="status-history-newStatus" name="newStatus" data-cy="newStatus" type="select">
                {issueStatusValues.map(issueStatus => (
                  <option value={issueStatus} key={issueStatus}>
                    {issueStatus}
                  </option>
                ))}
              </ValidatedField>
              <ValidatedField
                label="Changed At"
                id="status-history-changedAt"
                name="changedAt"
                data-cy="changedAt"
                type="datetime-local"
                placeholder="YYYY-MM-DD HH:mm"
              />
              <ValidatedField
                label="Transition Note"
                id="status-history-transitionNote"
                name="transitionNote"
                data-cy="transitionNote"
                type="text"
              />
              <ValidatedField id="status-history-issue" name="issue" data-cy="issue" label="Issue" type="select">
                <option value="" key="0" />
                {issues
                  ? issues.map(otherEntity => (
                      <option value={otherEntity.id} key={otherEntity.id}>
                        {otherEntity.id}
                      </option>
                    ))
                  : null}
              </ValidatedField>
              <Button tag={Link} id="cancel-save" data-cy="entityCreateCancelButton" to="/status-history" replace color="info">
                <FontAwesomeIcon icon="arrow-left" />
                &nbsp;
                <span className="d-none d-md-inline">Back</span>
              </Button>
              &nbsp;
              <Button color="primary" id="save-entity" data-cy="entityCreateSaveButton" type="submit" disabled={updating}>
                <FontAwesomeIcon icon="save" />
                &nbsp; Save
              </Button>
            </ValidatedForm>
          )}
        </Col>
      </Row>
    </div>
  );
};

export default StatusHistoryUpdate;
