package com.alexia.socialmediaapp.ui;

import com.alexia.socialmediaapp.domain.UserProfile;
import com.alexia.socialmediaapp.exceptions.RepoException;
import com.alexia.socialmediaapp.exceptions.ServiceException;
import com.alexia.socialmediaapp.exceptions.ValidationException;
import com.alexia.socialmediaapp.service.FriendshipService;
import com.alexia.socialmediaapp.service.NetworkService;
import com.alexia.socialmediaapp.service.UserService;
import com.alexia.socialmediaapp.utils.paging.Page;
import com.alexia.socialmediaapp.utils.paging.Pageable;

import java.util.Scanner;
import java.util.function.Function;

public class ConsoleUI {
    private final UserService userService;
    private final FriendshipService friendshipService;
    private final NetworkService networkService;
    private final Scanner scanner;
    private final int pageSize;

    /**
     * Constructs the console UI with the required services and pagination size.
     *
     * @param userService       service for user operations
     * @param friendshipService service for friendship operations
     * @param networkService    service for community network queries
     * @param pageSize          number of elements displayed per page (must be greater than 0)
     * @throws IllegalArgumentException if {@code pageSize} is less than or equal to 0
     */
    public ConsoleUI(UserService userService, FriendshipService friendshipService, NetworkService networkService, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("Page size must be greater than 0!");
        }
        this.userService = userService;
        this.friendshipService = friendshipService;
        this.networkService = networkService;
        this.scanner = new Scanner(System.in);
        this.pageSize = pageSize;
    }

    private void menu() {
        System.out.println("===============MENU================");
        System.out.println("1.add user");
        System.out.println("2.delete user");
        System.out.println("3.view all users");
        System.out.println("4.add friend");
        System.out.println("5.remove friend");
        System.out.println("6.view number of communities");
        System.out.println("7.view most sociable community");
        System.out.println("8.view user's friends");
        System.out.println("0.exit");
        System.out.println("===================================");
    }

    public void run() {
        boolean isRunning = true;

        while (isRunning) {
            menu();
            System.out.print("Enter a command: ");
            String command = scanner.nextLine();

            switch (command) {
                case "1": {
                    System.out.print("Enter your name: ");
                    String name = scanner.nextLine();

                    System.out.print("Enter a username: ");
                    String userName = scanner.nextLine();

                    System.out.print("Enter your email: ");
                    String email = scanner.nextLine();

                    System.out.print("Enter your phone number: ");
                    String phone = scanner.nextLine();

                    System.out.print("Enter a password: ");
                    String password = scanner.nextLine();

                    try {
                        userService.addUser(email, phone, name, password, userName);
                        System.out.println("User added successfully!");
                    } catch (ServiceException | ValidationException | RepoException exp) {
                        System.out.println("Error: " + exp.getMessage());
                    }
                    break;
                }
                case "2": {
                    System.out.print("Enter the username: ");
                    String userName = scanner.nextLine();

                    System.out.print("Are you sure? y/n: ");
                    String cmd = scanner.nextLine();

                    switch (cmd) {
                        case "y": {
                            try {
                                userService.deleteUser(userName);
                                System.out.println("User was successfully deleted!");
                            } catch (ServiceException | ValidationException | RepoException exp) {
                                System.out.println("Error: " + exp.getMessage());
                            }
                            break;
                        }
                        case "n": {
                            System.out.println("Deletion cancelled.");
                            break;
                        }
                        default: {
                            System.out.println("Invalid option.");
                            break;
                        }
                    }
                    break;
                }
                case "3": {
                    viewUsersPaginated();
                    break;
                }
                case "4": {
                    System.out.print("Enter the first username: ");
                    String user1 = scanner.nextLine();

                    System.out.print("Enter the second username: ");
                    String user2 = scanner.nextLine();

                    try {
                        friendshipService.addFriend(user1, user2);
                        System.out.println("Friendship added successfully!");
                    } catch (ServiceException | ValidationException | RepoException exp) {
                        System.out.println("Error: " + exp.getMessage());
                    }
                    break;
                }
                case "5": {
                    System.out.print("Enter the first username: ");
                    String user1 = scanner.nextLine();

                    System.out.print("Enter the second username: ");
                    String user2 = scanner.nextLine();

                    System.out.print("Are you sure? y/n: ");
                    String cmd = scanner.nextLine();

                    switch (cmd) {
                        case "y": {
                            try {
                                friendshipService.removeFriend(user1, user2);
                                System.out.println("Friendship was successfully deleted!");
                            } catch (ValidationException | RepoException | ServiceException exp) {
                                System.out.println("Error: " + exp.getMessage());
                            }
                            break;
                        }
                        case "n": {
                            System.out.println("Deletion cancelled.");
                            break;
                        }
                        default: {
                            System.out.println("Invalid option.");
                            break;
                        }
                    }
                    break;
                }
                case "6": {
                    try {
                        int nr = networkService.getNumberOfCommunities();
                        System.out.println("Number of communities: " + nr);
                    } catch (ServiceException | ValidationException | RepoException exp) {
                        System.out.println(exp.getMessage());
                    }
                    break;
                }
                case "7": {
                    try {
                        for (Integer id : networkService.getMostSociableCommunity()) {
                            UserProfile user = userService.getProfileDetails(id).get();
                            System.out.print(user.getUserName() + "<-->");
                        }
                        System.out.println();
                    } catch (ServiceException | ValidationException | RepoException exp) {
                        System.out.println(exp.getMessage());
                    }
                    break;
                }
                case "8": {
                    viewFriendsPaginated();
                    break;
                }
                case "0": {
                    System.out.println("Exiting...");
                    isRunning = false;
                    break;
                }
                default: {
                    System.out.println("Please enter a valid number from the menu!");
                    break;
                }
            }
        }
    }

    /**
     * Displays all registered users using interactive pagination.
     */
    private void viewUsersPaginated() {
        browsePages(
                pageable -> userService.getUsersOnPage(pageable),
                "There are no users!"
        );
    }

    /**
     * Prompts for a user ID and displays that user's friends using interactive pagination.
     */
    private void viewFriendsPaginated() {
        System.out.print("Enter the user ID: ");
        try {
            int userId = Integer.parseInt(scanner.nextLine().trim());
            browsePages(
                    pageable -> friendshipService.getFriendsOnPage(userId, pageable),
                    "This user has no friends!"
            );
        } catch (NumberFormatException e) {
            System.out.println("Error: Please enter a valid integer ID!");
        }
    }

    /**
     * Handles interactive forward and backward page navigation for a paginated user query.
     *
     * @param pageFetcher  function that retrieves a {@link Page} of {@link UserProfile} for a given {@link Pageable}
     * @param emptyMessage message displayed when the result set contains zero elements
     */
    private void browsePages(Function<Pageable, Page<UserProfile>> pageFetcher, String emptyMessage) {
        int currentPage = 0;

        while (true) {
            try {
                Page<UserProfile> page = pageFetcher.apply(new Pageable(currentPage, pageSize));
                Iterable<UserProfile> elements = page.getElementsOnPage();
                int totalElements = page.getTotalNumberOfElements();
                int totalPages = (int) Math.ceil((double) totalElements / pageSize);

                if (totalPages == 0) {
                    System.out.println(emptyMessage);
                    System.out.println("Pagina 0 din 0");
                    return;
                }

                if (currentPage >= totalPages) {
                    currentPage = totalPages - 1;
                    continue;
                }

                System.out.println("-----------------------------------");
                for (UserProfile user : elements) {
                    System.out.println("[" + user.getId() + "] @" + user.getUserName() + " - " + user.getName() + " Bio: " + user.getBio());
                }
                System.out.println("Pege " + (currentPage + 1) + " / " + totalPages);

                StringBuilder nav = new StringBuilder("Navigation: ");
                if (currentPage > 0) {
                    nav.append("[p] Previous | ");
                }
                if (currentPage + 1 < totalPages) {
                    nav.append("[n] Next | ");
                }
                nav.append("[0] Back to menu: ");
                System.out.print(nav);

                String navCommand = scanner.nextLine().trim().toLowerCase();
                switch (navCommand) {
                    case "n": {
                        if (currentPage + 1 < totalPages) {
                            currentPage++;
                        } else {
                            System.out.println("You are already on the last page!");
                        }
                        break;
                    }
                    case "p": {
                        if (currentPage > 0) {
                            currentPage--;
                        } else {
                            System.out.println("You are already on the first page!");
                        }
                        break;
                    }
                    case "0": {
                        return;
                    }
                    default: {
                        System.out.println("Invalid navigation command!");
                        break;
                    }
                }
            } catch (ServiceException | RepoException | IllegalArgumentException | UnsupportedOperationException exp) {
                System.out.println("Error: " + exp.getMessage());
                return;
            }
        }
    }
}