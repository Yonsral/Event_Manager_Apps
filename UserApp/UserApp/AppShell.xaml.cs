using UserApp.Views;

namespace UserApp;

/// <summary>
/// Root MAUI Shell defining the Explore and Favourites TabBar and detail route registration.
/// </summary>
public partial class AppShell : Shell
{
    public AppShell()
    {
        InitializeComponent();
        Routing.RegisterRoute(nameof(EventDetailPage), typeof(EventDetailPage));
    }
}
