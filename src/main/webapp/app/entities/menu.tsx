import React from 'react';

import MenuItem from 'app/shared/layout/menus/menu-item';

const EntitiesMenu = () => {
  return (
    <>
      {/* prettier-ignore */}
      <MenuItem icon="asterisk" to="/customer">
        Customer
      </MenuItem>
      <MenuItem icon="asterisk" to="/transaction">
        Transaction
      </MenuItem>
      <MenuItem icon="asterisk" to="/shipping">
        Shipping
      </MenuItem>
      <MenuItem icon="asterisk" to="/subscription">
        Subscription
      </MenuItem>
      <MenuItem icon="asterisk" to="/issue">
        Issue
      </MenuItem>
      <MenuItem icon="asterisk" to="/installment-plan">
        Installment Plan
      </MenuItem>
      <MenuItem icon="asterisk" to="/status-history">
        Status History
      </MenuItem>
      <MenuItem icon="asterisk" to="/decision">
        Decision
      </MenuItem>
      {/* jhipster-needle-add-entity-to-menu - JHipster will add entities to the menu here */}
    </>
  );
};

export default EntitiesMenu;
