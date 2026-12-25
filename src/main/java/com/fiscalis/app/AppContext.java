package com.fiscalis.app;

import com.fiscalis.dao.AuditDAO;
import com.fiscalis.dao.ClientLinkDAO;
import com.fiscalis.dao.PaymentSlipDAO;
import com.fiscalis.dao.TaxConfigDAO;
import com.fiscalis.dao.TaxReturnDAO;
import com.fiscalis.dao.UserDAO;
import com.fiscalis.dao.WealthDAO;
import com.fiscalis.dao.mysql.ConnectionProvider;
import com.fiscalis.dao.mysql.DemoDataSeeder;
import com.fiscalis.dao.mysql.MySqlAuditDAO;
import com.fiscalis.dao.mysql.MySqlClientLinkDAO;
import com.fiscalis.dao.mysql.MySqlPaymentSlipDAO;
import com.fiscalis.dao.mysql.MySqlTaxConfigDAO;
import com.fiscalis.dao.mysql.MySqlTaxReturnDAO;
import com.fiscalis.dao.mysql.MySqlUserDAO;
import com.fiscalis.dao.mysql.MySqlWealthDAO;
import com.fiscalis.dao.mysql.SchemaInitializer;
import com.fiscalis.document.DocumentFactory;
import com.fiscalis.domain.Session;
import com.fiscalis.payment.MockPaymentGateway;
import com.fiscalis.payment.PaymentGateway;
import com.fiscalis.payroll.PayrollService;
import com.fiscalis.tax.TaxStrategyFactory;
import com.fiscalis.util.ActionLogger;
import com.fiscalis.util.Dates;
import com.fiscalis.util.IdentityValidator;
import com.fiscalis.util.MockFbrService;
import com.fiscalis.util.PasswordHasher;
import com.fiscalis.util.ReturnValidator;
import com.fiscalis.wealth.WealthReconciler;

import java.util.List;

/**
 * Composition root: the only place that knows the concrete classes (MySQL DAOs, mock gateway).
 * Switching to another database = a new dao package and new lines here ("design for change").
 * Also holds the logged-in Session and the tax year chosen in the top bar.
 */
public class AppContext {

    private final ConnectionProvider connectionProvider;
    private final SchemaInitializer schemaInitializer;
    private final UserDAO userDAO;
    private final TaxReturnDAO taxReturnDAO;
    private final WealthDAO wealthDAO;
    private final PaymentSlipDAO paymentSlipDAO;
    private final ClientLinkDAO clientLinkDAO;
    private final AuditDAO auditDAO;
    private final TaxConfigDAO taxConfigDAO;
    private final PaymentGateway paymentGateway;
    private final DocumentFactory documentFactory = new DocumentFactory();
    private final TaxStrategyFactory taxStrategyFactory = new TaxStrategyFactory();
    private final WealthReconciler wealthReconciler = new WealthReconciler();
    private final IdentityValidator identityValidator = new IdentityValidator();
    private final PasswordHasher passwordHasher = new PasswordHasher();
    private final MockFbrService fbrService = new MockFbrService();
    private final ReturnValidator returnValidator = new ReturnValidator();
    private final PayrollService payrollService = new PayrollService();
    private final ActionLogger actionLogger;

    private Session currentSession;
    private int selectedTaxYear = Dates.today().getYear();

    public AppContext() {
        connectionProvider = new ConnectionProvider();
        schemaInitializer = new SchemaInitializer(connectionProvider, new DemoDataSeeder(connectionProvider));
        userDAO = new MySqlUserDAO(connectionProvider);
        taxReturnDAO = new MySqlTaxReturnDAO(connectionProvider);
        wealthDAO = new MySqlWealthDAO(connectionProvider);
        paymentSlipDAO = new MySqlPaymentSlipDAO(connectionProvider);
        clientLinkDAO = new MySqlClientLinkDAO(connectionProvider);
        auditDAO = new MySqlAuditDAO(connectionProvider);
        taxConfigDAO = new MySqlTaxConfigDAO(connectionProvider);
        paymentGateway = new MockPaymentGateway();
        actionLogger = new ActionLogger(userDAO);
    }

    /** Creates the database if needed and picks the latest configured tax year as the default. */
    public void initializeDatabase() {
        schemaInitializer.initialize();
        List<Integer> years = taxConfigDAO.getAvailableYears();
        if (!years.isEmpty()) {
            selectedTaxYear = years.get(years.size() - 1);
        }
    }

    public void resetDatabase() {
        schemaInitializer.reset();
    }

    public void logout() {
        currentSession = null;
    }

    public Session getCurrentSession() { return currentSession; }
    public void setCurrentSession(Session session) { this.currentSession = session; }
    public int getSelectedTaxYear() { return selectedTaxYear; }
    public void setSelectedTaxYear(int year) { this.selectedTaxYear = year; }

    public ConnectionProvider getConnectionProvider() { return connectionProvider; }
    public UserDAO getUserDAO() { return userDAO; }
    public TaxReturnDAO getTaxReturnDAO() { return taxReturnDAO; }
    public WealthDAO getWealthDAO() { return wealthDAO; }
    public PaymentSlipDAO getPaymentSlipDAO() { return paymentSlipDAO; }
    public ClientLinkDAO getClientLinkDAO() { return clientLinkDAO; }
    public AuditDAO getAuditDAO() { return auditDAO; }
    public TaxConfigDAO getTaxConfigDAO() { return taxConfigDAO; }
    public PaymentGateway getPaymentGateway() { return paymentGateway; }
    public DocumentFactory getDocumentFactory() { return documentFactory; }
    public TaxStrategyFactory getTaxStrategyFactory() { return taxStrategyFactory; }
    public WealthReconciler getWealthReconciler() { return wealthReconciler; }
    public IdentityValidator getIdentityValidator() { return identityValidator; }
    public PasswordHasher getPasswordHasher() { return passwordHasher; }
    public MockFbrService getFbrService() { return fbrService; }
    public ReturnValidator getReturnValidator() { return returnValidator; }
    public PayrollService getPayrollService() { return payrollService; }
    public ActionLogger getActionLogger() { return actionLogger; }
}
