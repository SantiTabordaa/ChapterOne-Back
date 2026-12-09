package com.utn.chapterone.services;

import org.springframework.web.util.HtmlUtils;

public final class EmailTemplates {

    public record EmailContent(String subject, String plainText, String html) {
    }

    private EmailTemplates() {
    }

    public static EmailContent buildPasswordResetEmail(
            String displayName,
            String resetUrl,
            long expirationMinutes
    ) {
        String safeName = HtmlUtils.htmlEscape(displayName == null || displayName.isBlank() ? "lector" : displayName);
        String safeUrl = HtmlUtils.htmlEscape(resetUrl);

        String subject = "Restablecé tu contraseña — Chapter One";

        String plainText = "Hola " + (displayName == null || displayName.isBlank() ? "lector" : displayName) + ",\n\n"
                + "Recibimos una solicitud para restablecer la contraseña de tu cuenta en Chapter One.\n\n"
                + "Abrí el siguiente enlace para elegir una nueva contraseña (vence en " + expirationMinutes + " minutos):\n"
                + resetUrl + "\n\n"
                + "Si no solicitaste este cambio, podés ignorar este correo de forma segura: tu contraseña actual no se modificará.\n\n"
                + "— Equipo de Chapter One";

        String bodyHtml = """
                <p style="margin:0 0 16px 0;font-size:16px;line-height:1.65;color:#1f1b16;">
                  Hola <strong>%s</strong>,
                </p>
                <p style="margin:0 0 24px 0;font-size:15px;line-height:1.7;color:#5e544b;">
                  Recibimos una solicitud para restablecer la contraseña de tu cuenta en
                  <strong style="color:#1f1b16;">Chapter One</strong>. Hacé clic en el botón de abajo
                  para elegir una nueva contraseña.
                </p>
                <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%%" style="margin:0 0 24px 0;">
                  <tr>
                    <td align="center">
                      <a href="%s"
                         style="display:inline-block;background-color:#c7693c;color:#fff8ed;text-decoration:none;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:14px;font-weight:700;letter-spacing:0.06em;text-transform:uppercase;padding:14px 32px;border-radius:10px;">
                        Restablecer contraseña
                      </a>
                    </td>
                  </tr>
                </table>
                <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%%"
                       style="margin:0 0 24px 0;background-color:#f4efe6;border:1px solid #e8dfd2;border-radius:10px;">
                  <tr>
                    <td style="padding:14px 18px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:13px;line-height:1.55;color:#5e544b;">
                      <strong style="color:#8b3f1f;">Importante:</strong> este enlace es de un solo uso y vence en
                      <strong style="color:#1f1b16;">%d minutos</strong>. Si no pediste restablecer tu contraseña,
                      podés ignorar este mensaje con tranquilidad.
                    </td>
                  </tr>
                </table>
                <p style="margin:0 0 8px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;line-height:1.5;color:#5e544b;">
                  Si el botón no funciona, copiá y pegá este enlace en tu navegador:
                </p>
                <p style="margin:0;font-family:'Courier New',Courier,monospace;font-size:12px;line-height:1.5;word-break:break-all;">
                  <a href="%s" style="color:#8b3f1f;text-decoration:underline;">%s</a>
                </p>
                """.formatted(safeName, safeUrl, expirationMinutes, safeUrl, safeUrl);

        String html = wrapInLayout(
                "Enlace para restablecer tu contraseña en Chapter One (válido por " + expirationMinutes + " min).",
                "Seguridad de la cuenta",
                "Restablecé tu contraseña",
                bodyHtml,
                "Recibiste este correo porque se solicitó un restablecimiento de contraseña para tu cuenta en Chapter One."
        );

        return new EmailContent(subject, plainText, html);
    }

    public static String wrapInLayout(
            String preheader,
            String eyebrow,
            String heading,
            String contentHtml,
            String footerNote
    ) {
        String safePreheader = HtmlUtils.htmlEscape(preheader == null ? "" : preheader);
        String safeEyebrow = HtmlUtils.htmlEscape(eyebrow == null ? "" : eyebrow);
        String safeHeading = HtmlUtils.htmlEscape(heading == null ? "" : heading);
        String safeFooter = HtmlUtils.htmlEscape(footerNote == null ? "" : footerNote);

        return """
                <!DOCTYPE html>
                <html lang="es">
                <head>
                  <meta charset="UTF-8" />
                  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                  <title>%s</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f4efe6;font-family:Georgia,'Times New Roman',serif;color:#1f1b16;-webkit-font-smoothing:antialiased;">
                  <div style="display:none;max-height:0;overflow:hidden;opacity:0;color:transparent;">
                    %s
                  </div>
                  <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%%" style="background-color:#f4efe6;padding:36px 16px;">
                    <tr>
                      <td align="center">
                        <table role="presentation" cellpadding="0" cellspacing="0" border="0" width="100%%" style="max-width:560px;background-color:#fff8ed;border:1px solid #e8dfd2;border-radius:16px;overflow:hidden;">
                          <tr>
                            <td style="height:5px;background-color:#c7693c;font-size:0;line-height:0;">&nbsp;</td>
                          </tr>
                          <tr>
                            <td style="padding:28px 36px 20px 36px;border-bottom:1px solid #e8dfd2;text-align:center;">
                              <div style="font-family:Georgia,'Times New Roman',serif;font-size:24px;font-weight:700;letter-spacing:0.04em;color:#1f1b16;">
                                Chapter One
                              </div>
                              <div style="margin-top:4px;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;letter-spacing:0.16em;text-transform:uppercase;color:#8b3f1f;">
                                Comunidad de lectores
                              </div>
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:32px 36px 28px 36px;">
                              <div style="margin:0 0 8px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;font-weight:700;letter-spacing:0.14em;text-transform:uppercase;color:#c7693c;">
                                %s
                              </div>
                              <h1 style="margin:0 0 22px 0;font-family:Georgia,'Times New Roman',serif;font-size:24px;font-weight:700;line-height:1.3;color:#1f1b16;">
                                %s
                              </h1>
                              %s
                            </td>
                          </tr>
                          <tr>
                            <td style="padding:20px 36px 26px 36px;background-color:#f9f4eb;border-top:1px solid #e8dfd2;text-align:center;">
                              <p style="margin:0 0 8px 0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:12px;line-height:1.5;color:#5e544b;">
                                %s
                              </p>
                              <p style="margin:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;font-size:11px;color:#8b7e72;">
                                &copy; Chapter One &middot; Plataforma de lectura y clubes literarios
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(safeHeading, safePreheader, safeEyebrow, safeHeading, contentHtml, safeFooter);
    }
}
