import React, { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import { Alert, Button, Col, FormGroup, Input, Label, Modal, ModalBody, ModalFooter, ModalHeader, Row } from 'reactstrap';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import axios from 'axios';
import { toast } from 'react-toastify';

export const IssueReviewDialog = () => {
  const navigate = useNavigate();
  const { id } = useParams<'id'>();
  const [loading, setLoading] = useState(false);
  const [issue, setIssue] = useState<any>(null);
  const [takenAction, setTakenAction] = useState('');
  const [reasoning, setReasoning] = useState('');
  const [agreedWithAi, setAgreedWithAi] = useState<boolean | null>(null);
  const [modifiedAiRecommendation, setModifiedAiRecommendation] = useState(false);

  useEffect(() => {
    const fetchIssue = async () => {
      try {
        const response = await axios.get(`/api/issues/${id}`);
        setIssue(response.data);
      } catch (error) {
        console.error('Error fetching issue:', error);
        toast.error('Failed to load issue details');
      }
    };
    fetchIssue();
  }, [id]);

  const handleClose = () => {
    navigate('/issue');
  };

  const isOverride = issue?.decision && !issue.decision.isHumanOverride;

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();

    if (!takenAction) {
      toast.error('Please select an action');
      return;
    }

    if (agreedWithAi === null) {
      toast.error('Please indicate if you agree with the AI recommendation');
      return;
    }

    setLoading(true);

    try {
      await axios.post(`/api/issues/${id}/review`, {
        takenAction,
        reasoning,
        agreedWithAi,
        modifiedAiRecommendation,
      });

      toast.success('Review submitted successfully');
      handleClose();
    } catch (error) {
      console.error('Error submitting review:', error);
      toast.error('Failed to submit review. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Modal isOpen toggle={handleClose} size="lg">
      <ModalHeader toggle={handleClose}>{isOverride ? 'Override AI Decision' : 'Submit Human Review'}</ModalHeader>
      <form onSubmit={handleSubmit}>
        <ModalBody>
          {isOverride && issue?.decision && (
            <Alert color="info">
              <strong>Overriding AI Decision:</strong>
              <ul className="mb-0 mt-2">
                <li>
                  AI Action: <strong>{issue.decision.finalAction}</strong>
                </li>
                <li>AI Decided: {new Date(issue.decision.decidedAt).toLocaleString()}</li>
                <li>You are about to override this automatic decision with your human judgment.</li>
              </ul>
            </Alert>
          )}

          {issue && (
            <Alert color="secondary">
              <strong>Issue Context:</strong>
              <ul className="mb-0 mt-2">
                <li>
                  AI Recommendation: <strong>{issue.aiRecommendation}</strong>
                </li>
                <li>
                  AI Confidence: <strong>{(issue.aiConfidence * 100).toFixed(1)}%</strong>
                </li>
                {issue.aiReasoning && <li>AI Reasoning: {issue.aiReasoning.substring(0, 200)}...</li>}
              </ul>
            </Alert>
          )}
          <Row>
            <Col md="12">
              <FormGroup>
                <Label for="takenAction">Action to Take *</Label>
                <Input
                  type="select"
                  name="takenAction"
                  id="takenAction"
                  value={takenAction}
                  onChange={e => setTakenAction(e.target.value)}
                  required
                >
                  <option value="">Select an action...</option>
                  <option value="RETRY_PAYMENT">Retry Payment</option>
                  <option value="MODIFY_PLAN">Modify Plan</option>
                  <option value="REFUND">Refund</option>
                  <option value="CANCEL_PLAN">Cancel Plan</option>
                  <option value="REJECT_DISPUTE">Reject Dispute</option>
                  <option value="NO_ACTION">No Action</option>
                </Input>
              </FormGroup>
            </Col>
          </Row>

          <Row>
            <Col md="12">
              <FormGroup>
                <Label for="reasoning">Reasoning (Optional)</Label>
                <Input
                  type="textarea"
                  name="reasoning"
                  id="reasoning"
                  value={reasoning}
                  onChange={e => setReasoning(e.target.value)}
                  rows={4}
                  placeholder="Explain your decision..."
                />
              </FormGroup>
            </Col>
          </Row>

          <Row>
            <Col md="12">
              <FormGroup>
                <Label>Do you agree with the AI recommendation? *</Label>
                <div>
                  <FormGroup check inline>
                    <Input
                      type="radio"
                      name="agreedWithAi"
                      id="agreedYes"
                      checked={agreedWithAi === true}
                      onChange={() => setAgreedWithAi(true)}
                      required
                    />
                    <Label check for="agreedYes">
                      Yes
                    </Label>
                  </FormGroup>
                  <FormGroup check inline>
                    <Input
                      type="radio"
                      name="agreedWithAi"
                      id="agreedNo"
                      checked={agreedWithAi === false}
                      onChange={() => setAgreedWithAi(false)}
                      required
                    />
                    <Label check for="agreedNo">
                      No
                    </Label>
                  </FormGroup>
                </div>
              </FormGroup>
            </Col>
          </Row>

          <Row>
            <Col md="12">
              <FormGroup check>
                <Input
                  type="checkbox"
                  name="modifiedAiRecommendation"
                  id="modifiedAiRecommendation"
                  checked={modifiedAiRecommendation}
                  onChange={e => setModifiedAiRecommendation(e.target.checked)}
                />
                <Label check for="modifiedAiRecommendation">
                  I modified the AI recommendation
                </Label>
              </FormGroup>
            </Col>
          </Row>
        </ModalBody>
        <ModalFooter>
          <Button color="secondary" onClick={handleClose} disabled={loading}>
            <FontAwesomeIcon icon="ban" />
            &nbsp; Cancel
          </Button>
          <Button color="primary" type="submit" disabled={loading}>
            <FontAwesomeIcon icon="check" />
            &nbsp; Submit Review
          </Button>
        </ModalFooter>
      </form>
    </Modal>
  );
};

export default IssueReviewDialog;
