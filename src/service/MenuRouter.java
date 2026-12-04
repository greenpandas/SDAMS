package service;

import model.User;

@Deprecated
public class MenuRouter {

    @Deprecated
    public void route(User user) {
        throw new UnsupportedOperationException(
                "The console menu is disabled. Start SDAMS with gui.LoginForm.");
    }
}
