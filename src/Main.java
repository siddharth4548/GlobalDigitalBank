import com.gdb.apis.integrations.HttpAadharApiService;
import com.gdb.apis.integrations.IAadharApiService;
// StubAadharApiService import removed — use only when switching to mock mode for testing
import com.gdb.controllers.AccountController;
import com.gdb.controllers.IAccountController;
import com.gdb.controllers.ITransactionController;
import com.gdb.controllers.TransactionController;
import com.gdb.repositories.AccountRepository;
import com.gdb.repositories.IAccountRepository;
import com.gdb.repositories.ITransactionRepository;
import com.gdb.repositories.TransactionRepository;
import com.gdb.services.AccountService;
import com.gdb.services.AccountServiceCurrentImpl;
import com.gdb.services.AccountServiceImplFactory;
import com.gdb.services.AccountServiceSavingsImpl;
import com.gdb.services.IAccountService;
import com.gdb.services.ITransactionService;
import com.gdb.services.TransactionLogService;
import com.gdb.services.TransactionService;
import com.gdb.ui.AccountUI;
import com.gdb.ui.HomeUI;
import com.gdb.ui.TransactionUI;
import com.gdb.utils.AccountValidator;
import com.gdb.utils.TransactionValidator;

public class Main {
    public static void main(String[] args) {

        // Initialize the validators
        AccountValidator accountValidator = new AccountValidator();
        TransactionValidator transactionValidator = new TransactionValidator();

        // Initialize the repositories
        IAccountRepository accountRepository = new AccountRepository();
        ITransactionRepository transactionRepository = new TransactionRepository();

        // Initialize the services
        IAadharApiService aadharApiService = new HttpAadharApiService();

        // Strategy Registration
        AccountServiceImplFactory.register(com.gdb.dtos.OpenSavingsAccountDTO.class, 
            new AccountServiceSavingsImpl(accountRepository, aadharApiService));        AccountServiceImplFactory.register(com.gdb.dtos.OpenCurrentAccountDTO.class, 
            new AccountServiceCurrentImpl(accountRepository));

        IAccountService accountService = new AccountService();
        TransactionLogService transactionLogService = new TransactionLogService();
        ITransactionService transactionService = new TransactionService(accountRepository, transactionRepository,
                transactionLogService);

        // Initialize the controllers
        ITransactionController transactionController = new TransactionController(transactionService,
                transactionValidator);
        IAccountController accountController = new AccountController(accountService, accountValidator);

        AccountUI accountUI = new AccountUI(accountController);
        TransactionUI transactionUI = new TransactionUI(transactionController);

        var homeUI = new HomeUI(accountUI, transactionUI);

        homeUI.showUI();
    }
}
