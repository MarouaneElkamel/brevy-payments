import customer from 'app/entities/customer/customer.reducer';
import decision from 'app/entities/decision/decision.reducer';
import installmentPlan from 'app/entities/installment-plan/installment-plan.reducer';
import issue from 'app/entities/issue/issue.reducer';
import shipping from 'app/entities/shipping/shipping.reducer';
import statusHistory from 'app/entities/status-history/status-history.reducer';
import subscription from 'app/entities/subscription/subscription.reducer';
import transaction from 'app/entities/transaction/transaction.reducer';
/* jhipster-needle-add-reducer-import - JHipster will add reducer here */

const entitiesReducers = {
  customer,
  transaction,
  shipping,
  subscription,
  issue,
  installmentPlan,
  statusHistory,
  decision,
  /* jhipster-needle-add-reducer-combine - JHipster will add reducer here */
};

export default entitiesReducers;
