package com.uxplima.joinitems.application.message;

import com.uxplima.uxmlib.text.message.MessageKey;

public enum Keys implements MessageKey {
    LANGUAGE_CURRENT("language.current", "<tag:'ITEMS'> <body>You read this in <value><language><body>."),
    LANGUAGE_CHOICES("language.choices", "<tag:'ITEMS'> <body>You may read it in <value><languages><body>."),
    LANGUAGE_CHANGED("language.changed", "<tag:'ITEMS'> <body>You now read this in <value><language><body>."),
    LANGUAGE_ALREADY("language.already", "<tag:'ITEMS'> <body>You already read this in <value><language><body>."),
    LANGUAGE_RESET("language.reset", "<tag:'ITEMS'> <body>You no longer have a language of your own."),
    LANGUAGE_SEPARATOR("language.separator", "<dim>, "),
    LANGUAGE_UNKNOWN(
            "language.unknown",
            "<etag:'ERROR'> <body>This server has no <value><input><body>. It has <value><languages><body>."),
    LANGUAGE_FORCED(
            "language.forced",
            "<etag:'ERROR'> <body>This server reads one language, and it is <value><language><body>."),
    LANGUAGE_SET_PLAYER(
            "language.set-player", "<tag:'ITEMS'> <value><player><body> now reads <value><language><body>."),
    LANGUAGE_SET_PLAYER_AWAY(
            "language.set-player-away",
            "<tag:'ITEMS'> <value><player><body> is away and reads <value><language><body> from their next join."),
    LANGUAGE_RESET_PLAYER(
            "language.reset-player", "<tag:'ITEMS'> <value><player><body> no longer has a language of their own."),
    LANGUAGE_RESET_PLAYER_AWAY(
            "language.reset-player-away",
            "<tag:'ITEMS'> <value><player><body> is away, and their language is cleared at their next join."),
    LANGUAGE_FORCED_ANYWAY(
            "language.forced-anyway",
            "<tag:'ITEMS'> <body>It is kept, and everyone reads <value><language><body> while that is forced."),
    LANGUAGE_UNKNOWN_PLAYER(
            "language.unknown-player", "<etag:'ERROR'> <body>Nobody called <value><input><body> has played here."),

    USAGE("admin.usage", "<tag:'ITEMS'> <body>Add <value>help<body> after this command to see everything it does."),
    VERSION("admin.version", "<tag:'ITEMS'> <body>uxmJoinItems <value><version>"),
    RELOADED(
            "admin.reloaded",
            "<tag:'ITEMS'> <body><value><items><body> items are loaded again, in <value><ms><body> ms."),
    RELOAD_FAILED("admin.reload-failed", "<etag:'ERROR'> <body>The reload failed. The console holds the reason."),
    ITEM_GIVEN("admin.item-given", "<tag:'ITEMS'> <body><value><item><body> is now with <value><player><body>."),
    ITEMS_GIVEN(
            "admin.items-given", "<tag:'ITEMS'> <body><value><count><body> items are now with <value><player><body>."),
    ITEMS_CLEARED(
            "admin.items-cleared",
            "<tag:'ITEMS'> <body><value><count><body> items are taken from <value><player><body>."),
    UNKNOWN_ITEM("admin.unknown-item", "<etag:'ERROR'> <body>There is no item defined under <value><item><body>."),
    TARGET_OFFLINE("admin.target-offline", "<etag:'ERROR'> <body><value><player><body> is not on this server."),
    OUTSIDE_REGION(
            "admin.outside-region",
            "<etag:'ERROR'> <body><value><player><body> is outside every region <value><item><body> allows."),
    GUARDED(
            "admin.guarded",
            "<etag:'ERROR'> <body><value><item><body> is held back: <value><player><body> is busy with"
                    + " something else."),
    NO_ROOM("admin.no-room", "<etag:'ERROR'> <body><value><player><body> has no free slot for <value><item><body>."),

    ITEM_COOLDOWN("item.cooldown", "<etag:'ERROR'> <body>Wait <value><seconds><body> seconds."),
    ITEM_UNBOUND(
            "item.unbound",
            "<tag:'ITEMS'> <body>Nothing is set on this item yet. An operator sets what it opens in <value>plugins/uxmJoinItems/items<body>."),

    ITEM_DESCRIPTION("item.description", " <icon>✎</icon> <info>Description "),
    ITEM_NAVIGATION("item.navigation", "    <crumb>Navigation "),
    ITEM_SELECTOR_TITLE("item.selector.title", " <icon>◆</icon> <h:'Server Selector':0> "),
    ITEM_SELECTOR_LINE_1("item.selector.line-1", "    <subtext>Every game this network runs, "),
    ITEM_SELECTOR_LINE_2("item.selector.line-2", "    <subtext>and the players on each one. "),
    ITEM_SELECTOR_ACTION("item.selector.action", " <icon>→</icon> <cta>Click<subtext> to choose a game "),
    ITEM_LOBBY_TITLE("item.lobby.title", " <icon>◆</icon> <h:'Lobby Selector':6> "),
    ITEM_LOBBY_LINE_1("item.lobby.line-1", "    <subtext>Every lobby of this server, "),
    ITEM_LOBBY_LINE_2("item.lobby.line-2", "    <subtext>and how full each one is. "),
    ITEM_LOBBY_ACTION("item.lobby.action", " <icon>→</icon> <cta>Right click<subtext> to choose a lobby "),
    ITEM_COSMETICS_TITLE("item.cosmetics.title", " <icon>◆</icon> <h:'Cosmetics':3> "),
    ITEM_COSMETICS_CRUMB("item.cosmetics.crumb", "    <crumb>Wardrobe "),
    ITEM_COSMETICS_LINE_1("item.cosmetics.line-1", "    <subtext>Trails, hats, balloons and more. "),
    ITEM_COSMETICS_LINE_2("item.cosmetics.line-2", "    <subtext>You wear one piece of each at a time. "),
    ITEM_COSMETICS_ACTION("item.cosmetics.action", " <icon>→</icon> <cta>Right click<subtext> to open the wardrobe "),
    EVENT_JOIN_WELCOME("event.join.welcome", "<tag:'LOBBY'> <body>Welcome to the lobby, <value><player><body>."),

    DOCTOR_HEADER("admin.doctor.header", "<h:'How this plugin is'>"),
    DOCTOR_OK("admin.doctor.ok", "<good>ok<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WARN("admin.doctor.warn", "<warn>warn<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_FAIL("admin.doctor.fail", "<bad>fail<body>  <value><check><body>: <subtext><said>"),
    DOCTOR_WELL("admin.doctor.well", "<tag:'ITEMS'> <body>Everything answered."),
    DOCTOR_UNWELL(
            "admin.doctor.unwell",
            "<etag:'ERROR'> <body>Something is wrong above. The console carries the whole of it."),
    DOCTOR_CHECK_CONTENT("admin.doctor.check.content", "content"),
    DOCTOR_CHECK_PLACEHOLDERS("admin.doctor.check.placeholders", "placeholders"),
    DOCTOR_CONTENT_NONE("admin.doctor.content.none", "no join item was read, so new players get nothing"),
    DOCTOR_CONTENT_READ("admin.doctor.content.read", "<count> read"),
    DOCTOR_PLACEHOLDERS_PUBLISHED("admin.doctor.placeholders.published", "published"),
    DOCTOR_PLACEHOLDERS_ABSENT(
            "admin.doctor.placeholders.absent",
            "PlaceholderAPI is not on this server, so our placeholders show nothing; the rest works");
    public static final String DOCTOR_CHECKS = "admin.doctor.check";

    private final String path;
    private final String defaultTemplate;

    Keys(String path, String defaultTemplate) {
        this.path = path;
        this.defaultTemplate = defaultTemplate;
    }

    @Override
    public String path() {
        return path;
    }

    @Override
    public String defaultTemplate() {
        return defaultTemplate;
    }
}
