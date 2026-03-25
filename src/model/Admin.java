package model;

public class Admin extends User {

    public Admin(int ID, String firstName, String lastName, String email, String password) {
        super(ID, firstName, lastName, email, password);
        this.actions = new Actionable[] {};
    }
}
