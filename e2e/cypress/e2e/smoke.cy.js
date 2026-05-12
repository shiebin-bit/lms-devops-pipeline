describe('LMS smoke flow', () => {
  it('loads the LMS frontend', () => {
    cy.visit('/');
    cy.contains(/login|lms|learning/i, { timeout: 15000 }).should('be.visible');
  });
});

