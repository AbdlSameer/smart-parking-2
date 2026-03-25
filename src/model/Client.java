package model;

public class Client extends User {

    public Client(int ID, String firstName, String lastName, String email, String password) {
        super(ID, firstName, lastName, email, password);
        this.actions = new Actionable[] {};
    }
}
