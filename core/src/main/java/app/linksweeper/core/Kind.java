package app.linksweeper.core;

import java.util.regex.Pattern;

/** What a removed parameter most likely reveals, judged by its name. */
public enum Kind {
    SHARER(Group.IDENTITY), DEVICE(Group.IDENTITY), SHARE_SESSION(Group.IDENTITY),
    AD_CLICK(Group.SOURCE), SOURCE(Group.SOURCE), AFFILIATE(Group.AFFILIATE), OTHER(Group.OTHER);

    public enum Group { IDENTITY, SOURCE, AFFILIATE, OTHER }

    public final Group group;

    Kind(Group group) { this.group = group; }

    private static final Pattern P_SESSION = p("share_session_id|share_id|unique_k|_r|xsec_source|s_trans|launchid|correlation_id");
    private static final Pattern P_DEVICE = p("i?did|.*_?iid|device_?id|buvid|deviceid|.*_anon_id|_ga|_gl|cid|share_plat|share_medium|app_platform|platform");
    private static final Pattern P_SHARER = p("u_code|vd_source|mid|.*user_?id|appuid|suid|un|sharer?_?(uid|id|redid|token)|shareredid|author_share|igsh(id)?|si|xmt|slof|rdid|mibextid|wtsid|sec_u?id|ut_sk|sp_tk|sharer.*|weiboauthoruid|_t");
    private static final Pattern P_CLICK = p(".*clid|srsltid|gbraid|wbraid|clickid|.*_clickid|ali_trackid");
    private static final Pattern P_AFF = p("tag|aff.*|.*_aff.*|ascsubtag|linkcode|ref_?|referr(er|al.*)|pid|ali_refid|pvid|algo_.*|duoduo.*|refer_share.*|cps.*");
    private static final Pattern P_SOURCE = p("[a-z]tm_.*|spm.*|scm.*|.*source.*|.*campaign.*|from.*|.*_from|share.*|ref_.*|feature|timestamp|ts|wm|s|t|seid|.*channel.*|luicode|lfid|msource|short_name|sourcetype|type|sct|region|titletype|with_sec_did|mc_.*|mkt_tok|_openstat");

    private static Pattern p(String regex) { return Pattern.compile(regex, Pattern.CASE_INSENSITIVE); }

    public static Kind of(String name) {
        if (P_SESSION.matcher(name).matches()) return SHARE_SESSION;
        if (P_SHARER.matcher(name).matches()) return SHARER;
        if (P_CLICK.matcher(name).matches()) return AD_CLICK;
        if (P_DEVICE.matcher(name).matches()) return DEVICE;
        if (P_AFF.matcher(name).matches()) return AFFILIATE;
        if (P_SOURCE.matcher(name).matches()) return SOURCE;
        return OTHER;
    }
}
