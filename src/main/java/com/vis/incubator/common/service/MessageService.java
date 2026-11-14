package com.vis.incubator.common.service;

import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class MessageService {

    private final MessageSource messageSource;

    public MessageService(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String getMessage(String code, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        return getMessage(code, locale, args);
    }

    public String getMessage(String code, Locale locale, Object... args) {
        if (code == null) {
            return "";
        }
        Locale targetLocale = (locale != null) ? locale : Locale.ENGLISH;
        return messageSource.getMessage(code, args, code, targetLocale);
    }

    public String getMessageWithDefault(String code, String defaultMessage, Object... args) {
        Locale locale = LocaleContextHolder.getLocale();
        return messageSource.getMessage(code, args, defaultMessage, locale);
    }
}
