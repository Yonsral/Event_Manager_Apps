using Microsoft.Extensions.Logging;
using UserApp.Services;
using UserApp.ViewModels;
using UserApp.Views;

namespace UserApp;

/// <summary>
/// Configures dependency injection, services, ViewModels, and Views for the MAUI application.
/// </summary>
public static class MauiProgram
{
    public static MauiApp CreateMauiApp()
    {
        var builder = MauiApp.CreateBuilder();
        builder
            .UseMauiApp<App>()
            .ConfigureFonts(fonts =>
            {
                fonts.AddFont("OpenSans-Regular.ttf", "OpenSansRegular");
                fonts.AddFont("OpenSans-Semibold.ttf", "OpenSansSemibold");
            });

#if DEBUG
        builder.Logging.AddDebug();
#endif

#if WINDOWS
        // Disable WinUI ListViewBase container transitions that can throw NullReferenceException
        // when CollectionView inside RefreshView updates items rapidly on Windows.
        Microsoft.Maui.Controls.Handlers.Items.CollectionViewHandler.Mapper.AppendToMapping(
            "DisableWinUIItemTransitions",
            (handler, _) =>
            {
                if (handler.PlatformView is Microsoft.UI.Xaml.Controls.ListViewBase listView)
                {
                    listView.ItemContainerTransitions = null;
                }
            });
#endif

        // Shared HTTP & Storage Services
        builder.Services.AddSingleton<HttpClient>(_ => new HttpClient
        {
            Timeout = TimeSpan.FromSeconds(15)
        });
        builder.Services.AddSingleton<IFirebaseService, FirebaseService>();
        builder.Services.AddSingleton<ILocalStorageService, LocalStorageService>();
        builder.Services.AddSingleton<IEventRepository, EventRepository>();

        // ViewModels
        builder.Services.AddSingleton<EventsViewModel>();
        builder.Services.AddSingleton<FavouritesViewModel>();
        builder.Services.AddTransient<EventDetailViewModel>();

        // Pages
        builder.Services.AddSingleton<ExplorePage>();
        builder.Services.AddSingleton<FavouritesPage>();
        builder.Services.AddTransient<EventDetailPage>();

        return builder.Build();
    }
}
