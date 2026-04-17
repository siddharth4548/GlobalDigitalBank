import com.gdb.apis.integrations.AadharApiService;
import com.gdb.apis.integrations.IAadharApiService;
import com.gdb.controllers.AccountController;
import com.gdb.controllers.IAccountController;
import com.gdb.repositories.AccountRepository;
import com.gdb.repositories.IAccountRepository;
import com.gdb.services.AccountService;
import com.gdb.services.IAccountService;
import com.gdb.ui.AccountUI;
import com.gdb.ui.HomeUI;
import com.gdb.ui.TransactionUI;
import com.gdb.utils.AccountValidator;

public class Main {
    public static void main(String[] args) {

        // Initialize the validators
        AccountValidator accountValidator = new AccountValidator();

        // Initialize the repositories
        IAccountRepository accountRepository = new AccountRepository();

        // Initialize the services
        IAadharApiService aadharApiService = new AadharApiService();
        IAccountService accountService = new AccountService(accountRepository, aadharApiService);

        // Initialize the controllers
        IAccountController accountController = new AccountController(accountService, accountValidator);

        AccountUI accountUI = new AccountUI(accountController);
        TransactionUI transactionUI = new TransactionUI();

        var homeUI = new HomeUI(accountUI, transactionUI);

        homeUI.showUI();
    }
}
