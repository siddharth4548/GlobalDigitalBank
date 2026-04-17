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

public class Main {
    public static void main(String[] args) {

        // Initialize the repostories
        IAccountRepository accountRepository = new AccountRepository();

        // Initialize the services
        IAadharApiService aadharApiService = new AadharApiService();
        IAccountService accountService = new AccountService(accountRepository, aadharApiService);

        // Initiliaze the controllers
        IAccountController accountController = new AccountController(accountService);

        AccountUI accountUI = new AccountUI(accountController);

        var homeUI = new HomeUI(accountUI);

        homeUI.showUI();
    }
}
