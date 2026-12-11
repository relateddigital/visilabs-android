package com.visilabs.inApp;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.media3.common.MediaItem;
import androidx.media3.exoplayer.ExoPlayer;

import com.bumptech.glide.Glide;
import com.squareup.picasso.Picasso;
import com.visilabs.InAppNotificationState;
import com.visilabs.Visilabs;
import com.visilabs.android.R;
import com.visilabs.android.databinding.ActivityTemplateBinding;
import com.visilabs.android.databinding.ActivityTemplateCarouselBinding;
import com.visilabs.android.databinding.NpsSecondPopUpBinding;
import com.visilabs.api.VisilabsUpdateDisplayState;
import com.visilabs.inApp.carousel.CarouselItem;
import com.visilabs.inApp.carousel.OnSwipeTouchListener;
import com.visilabs.inApp.inlineNpsWithNumber.InlineNpsWithNumbersView;
import com.visilabs.mailSub.Report;
import com.visilabs.util.AppUtils;
import com.visilabs.util.StringUtils;
import com.visilabs.util.VisilabsConstant;
import com.visilabs.view.BaseRating;
import com.visilabs.view.SmileRating;

import java.util.List;


public class TemplateActivity extends Activity implements SmileRating.OnSmileySelectionListener, SmileRating.OnRatingSelectedListener {
    enum NpsSecondPopUpType {
        IMAGE_TEXT_BUTTON,
        IMAGE_TEXT_BUTTON_IMAGE,
        FEEDBACK_FORM
    }

    enum NpsType {
        NPS,
        SMILE_RATING,
        NPS_WITH_NUMBERS,
        NPS_WITH_SECOND_POPUP,
        NPS_WITH_MULTIPLE_POPUP,
        NONE
    }

    private static final String LOG_TAG = "Template Activity";
    public static final String INTENT_ID_KEY = "INTENT_ID_KEY";
    private static final String CAROUSEL_LAST_INDEX_KEY = "carousel_last_index";
    InAppMessage mInAppMessage;
    private VisilabsUpdateDisplayState mUpdateDisplayState;
    private int mIntentId = -1;
    private ActivityTemplateBinding binding;
    private NpsSecondPopUpBinding bindingSecondPopUp;
    private ActivityTemplateCarouselBinding bindingCarousel;
    private boolean mIsCarousel = false;
    private List<CarouselItem> mCarouselItems;
    private int mCarouselPosition = -1;
    private boolean mIsRotation = false;
    private NpsSecondPopUpType secondPopUpType = NpsSecondPopUpType.IMAGE_TEXT_BUTTON;
    private NpsType npsType = NpsType.NONE;
    private InAppButtonInterface buttonCallback = null;
    private Boolean isNpsSecondPopupButtonClicked = false;
    private Boolean isNpsSecondPopupActivated = false;
    private ExoPlayer player = null;
    private ExoPlayer player2 = null;


    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (savedInstanceState != null) {
            mIntentId = savedInstanceState.getInt(INTENT_ID_KEY, Integer.MAX_VALUE);
        } else {
            mIntentId = getIntent().getIntExtra(INTENT_ID_KEY, Integer.MAX_VALUE);
        }

        mInAppMessage = getInAppMessage();

        if (mInAppMessage == null || mInAppMessage.getActionData() == null) {
            Log.e(LOG_TAG, "InAppMessage is null! Could not get display state!");
            mInAppMessage = null;
            VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
            finish();
        } else {


            buttonCallback = Visilabs.CallAPI().getInAppButtonInterface();

            View view;

            if (mInAppMessage.getActionData().getMsgType() == InAppActionType.CAROUSEL) {
                mIsCarousel = true;
                mCarouselItems = mInAppMessage.getActionData().getCarouselItems();
                if (mCarouselItems == null || mCarouselItems.isEmpty()) {
                    Log.e(LOG_TAG, "Carousel items are empty! Closing the in app.");
                    VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                    finish();
                    return;
                }
                bindingCarousel = ActivityTemplateCarouselBinding.inflate(getLayoutInflater());
                view = bindingCarousel.getRoot();
                if (savedInstanceState != null) {
                    mCarouselPosition = savedInstanceState.getInt(CAROUSEL_LAST_INDEX_KEY, -1);
                }
                if (mCarouselPosition < 0 || mCarouselPosition >= mCarouselItems.size()) {
                    mCarouselPosition = 0;
                }
            } else {
                mIsCarousel = false;
                binding = ActivityTemplateBinding.inflate(getLayoutInflater());
                view = binding.getRoot();
            }

            try {
                cacheResources();
            } catch (Exception e) {
                Log.e(LOG_TAG, "Could not cache the resources of the in app.", e);
            }

            setContentView(view);
            try {
                showInApp();
            } catch (Exception e) {
                Log.e(LOG_TAG, "Could not render the in app properly! Closing the in app.", e);
                VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                finish();
            }
        }
    }

    private void showInApp() {
        if (isShowingNpsInApp()) {
            if (isShowingInApp()) {
                if (mIsCarousel) {
                    if (mCarouselPosition == -1) {
                        mCarouselPosition = 0;
                    }
                    bindingCarousel.carouselContainer.setOnTouchListener(new OnSwipeTouchListener(getApplicationContext()) {
                        public void onSwipeRight() {
                            if (!isFirstCarousel()) {
                                releasePlayer();
                                mCarouselPosition--;
                                setupViewCarousel();
                            }
                        }

                        public void onSwipeLeft() {
                            if (!isLastCarousel()) {
                                releasePlayer();
                                mCarouselPosition++;
                                setupViewCarousel();
                            }
                        }
                    });
                    setupInitialViewCarousel();
                } else {
                    setUpView();
                }
            }
        } else {
            VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
            finish();
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(INTENT_ID_KEY, mIntentId);
        if (mIsCarousel) {
            outState.putInt(CAROUSEL_LAST_INDEX_KEY, mCarouselPosition);
        }
        mIsRotation = true;
    }

    private InAppMessage getInAppMessage() {

        InAppNotificationState inAppNotificationState;

        mUpdateDisplayState = VisilabsUpdateDisplayState.claimDisplayState(mIntentId);

        if (mUpdateDisplayState == null || mUpdateDisplayState.getDisplayState() == null) {
            return null;
        } else {
            inAppNotificationState =
                    (InAppNotificationState) mUpdateDisplayState.getDisplayState();
            if (inAppNotificationState != null) {
                return inAppNotificationState.getInAppMessage();
            } else {
                return null;
            }
        }
    }

    private void setUpView() {

        if (mInAppMessage.getActionData().getImg() != null &&
                !mInAppMessage.getActionData().getImg().equals("") &&
                !mInAppMessage.getActionData().getImg().isEmpty()) {
            binding.ivTemplate.setVisibility(View.VISIBLE);
            binding.videoView.setVisibility(View.GONE);
            if (AppUtils.isAnImage(mInAppMessage.getActionData().getImg())) {
                Picasso.get().load(mInAppMessage.getActionData().getImg()).into(binding.ivTemplate);
            } else {
                Glide.with(this)
                        .load(mInAppMessage.getActionData().getImg())
                        .into(binding.ivTemplate);
            }
        } else {
            binding.ivTemplate.setVisibility(View.GONE);
            if (mInAppMessage.getActionData().getVideoUrl() != null && !mInAppMessage.getActionData().getVideoUrl().equals("")) {
                String videoUrl = mInAppMessage.getActionData().getVideoUrl();
                if (videoUrl!= null && !videoUrl.isEmpty()) {
                    if (videoUrl.toLowerCase().contains("youtube.com") || videoUrl.toLowerCase().contains("youtu.be")) {
                        binding.videoView.setVisibility(View.GONE);
                        binding.webViewInapp.setVisibility(View.VISIBLE);
                    }
                    else {
                        binding.videoView.setVisibility(View.VISIBLE);
                        startPlayer();
                    }
                }


            } else {
                binding.videoView.setVisibility(View.GONE);
                releasePlayer();
            }
        }

        binding.smileRating.setOnSmileySelectionListener(this);
        binding.smileRating.setOnRatingSelectedListener(this);

        setCloseButton();

        setTemplate();

    }

    private void setTemplate() {


        if (mInAppMessage.getActionData().getBackground() != null && !mInAppMessage.getActionData().getBackground().equals("")) {
            try {
                binding.llBack.setBackgroundColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getBackground(), android.graphics.Color.BLACK));
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for background color\nSetting the default value.");
                e.printStackTrace();
            }
        }

        switch (mInAppMessage.getActionData().getMsgType()) {

            case IMAGE_TEXT_BUTTON:

                setTitle();
                setBody();
                setButton();
                if (mInAppMessage.getActionData().getSecondButtonFunction() != null
                        && !mInAppMessage.getActionData().getSecondButtonFunction().isEmpty()) {
                    setupSecondButton();
                }
                setPromotionCode();
                binding.ratingBar.setVisibility(View.GONE);
                binding.smileRating.setVisibility(View.GONE);

                break;

            case FULL_IMAGE:

                binding.tvBody.setVisibility(View.GONE);
                binding.tvTitle.setVisibility(View.GONE);
                binding.smileRating.setVisibility(View.GONE);
                binding.btnTemplate.setVisibility(View.GONE);

                binding.ivTemplate.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                        if (buttonCallback != null) {
                            Visilabs.CallAPI().setInAppButtonInterface(null);
                            buttonCallback.onPress(mInAppMessage.getActionData().getAndroidLnk());
                        } else {
                            if (mInAppMessage.getActionData().getAndroidLnk() != null && mInAppMessage.getActionData().getAndroidLnk().length() > 0) {
                                try {
                                    Intent viewIntent = new Intent(Intent.ACTION_VIEW, StringUtils.getURIfromUrlString(mInAppMessage.getActionData().getAndroidLnk()));
                                    startActivity(viewIntent);

                                } catch (final Exception e) {
                                    Log.i("Visilabs", "User doesn't have an activity for notification URI");
                                }
                            }
                        }
                        VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                        finish();
                    }
                });

                break;

            case IMAGE_BUTTON:

                binding.smileRating.setVisibility(View.GONE);
                binding.llTextContainer.setVisibility(View.GONE);
                setButton();

                break;

            case NPS:
                npsType = NpsType.NPS;
                setTitle();
                setBody();
                setButton();
                showNps();

                break;

            case SMILE_RATING:
                npsType = NpsType.SMILE_RATING;
                setBody();
                setTitle();
                setButton();
                showSmileRating();

                break;

            case NPS_WITH_NUMBERS:


                npsType = NpsType.NPS_WITH_NUMBERS;
                binding.smileRating.setVisibility(View.GONE);
                setBody();
                setTitle();
                setButton();
                showNpsWithNumbers();

                break;

            case NPS_AND_SECOND_POP_UP:
                npsType = NpsType.NPS_WITH_SECOND_POPUP;
                setNpsSecondPopUpCloseButton();
                setTitle();
                setBody();
                setNpsSecondPopUpButton();
                showNps();

                break;

            case NPS_WITH_MULTIPLE_POPUP:
                npsType = NpsType.NPS_WITH_MULTIPLE_POPUP;
                setupNpsWithMultiplePopup();
                break;

        }

    }

    private void setNpsSecondPopUpCloseButton() {
        String secondPopupType = mInAppMessage.getActionData().getSecondPopupType();
        switch (secondPopupType != null ? secondPopupType : "") {
            case "image_text_button": {
                secondPopUpType = NpsSecondPopUpType.IMAGE_TEXT_BUTTON;
                break;
            }

            case "image_text_button_image": {
                secondPopUpType = NpsSecondPopUpType.IMAGE_TEXT_BUTTON_IMAGE;
                break;
            }

            case "feedback_form": {
                secondPopUpType = NpsSecondPopUpType.FEEDBACK_FORM;
                break;
            }
        }
    }

    private void setTitle() {

        if (TextUtils.isEmpty(mInAppMessage.getActionData().getMsgTitle())) {
            binding.tvTitle.setVisibility(View.GONE);
        } else {
            if (mInAppMessage.getActionData().getMsgTitleBackgroundColor() != null &&
                    !mInAppMessage.getActionData().getMsgTitleBackgroundColor().equals("")) {
                InAppSafeUtils.setBackgroundColor(binding.tvTitle, mInAppMessage.getActionData().getMsgTitleBackgroundColor());
            }
            binding.tvTitle.setVisibility(View.VISIBLE);
            binding.tvTitle.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
            binding.tvTitle.setText(mInAppMessage.getActionData().getMsgTitle().replace("\\n", "\n"));
            if (mInAppMessage.getActionData().getMsgTitleColor() != null && !mInAppMessage.getActionData().getMsgTitleColor().equals("")) {
                try {
                    binding.tvTitle.setTextColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getMsgTitleColor(), android.graphics.Color.BLACK));
                } catch (Exception e) {
                    Log.w(LOG_TAG, "Could not parse the data given for message title color\nSetting the default value.");
                    e.printStackTrace();
                    binding.tvTitle.setTextColor(getResources().getColor(R.color.blue));
                }
            } else {
                binding.tvTitle.setTextColor(getResources().getColor(R.color.blue));
            }
            try {
                binding.tvTitle.setTextSize(Float.parseFloat(mInAppMessage.getActionData().getMsgBodyTextSize()) + 12);
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for message body text size\nSetting the default value.");
                e.printStackTrace();
                binding.tvTitle.setTextSize(16);
            }
        }
    }

    private void setBody() {

        if (TextUtils.isEmpty(mInAppMessage.getActionData().getMsgBody())) {
            binding.tvBody.setVisibility(View.GONE);
        } else {
            if (mInAppMessage.getActionData().getMsgBodyBackgroundColor() != null &&
                    !mInAppMessage.getActionData().getMsgBodyBackgroundColor().equals("")) {
                InAppSafeUtils.setBackgroundColor(binding.tvBody, mInAppMessage.getActionData().getMsgBodyBackgroundColor());
            }
            binding.tvBody.setText(mInAppMessage.getActionData().getMsgBody().replace("\\n", "\n"));
            binding.tvBody.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
            binding.tvBody.setVisibility(View.VISIBLE);
            if (mInAppMessage.getActionData().getMsgBodyColor() != null && !mInAppMessage.getActionData().getMsgBodyColor().equals("")) {
                try {
                    binding.tvBody.setTextColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getMsgBodyColor(), android.graphics.Color.BLACK));
                } catch (Exception e) {
                    Log.w(LOG_TAG, "Could not parse the data given for message body color\nSetting the default value.");
                    e.printStackTrace();
                }
            }
            try {
                binding.tvBody.setTextSize(Float.parseFloat(mInAppMessage.getActionData().getMsgBodyTextSize()) + 8);
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for message body text size\nSetting the default value.");
                e.printStackTrace();
                binding.tvBody.setTextSize(12);
            }
        }
    }

    private void setButton() {

        if (TextUtils.isEmpty(mInAppMessage.getActionData().getBtnText())) {
            binding.btnTemplate.setVisibility(View.GONE);
        } else {
            binding.btnTemplate.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
            binding.btnTemplate.setVisibility(View.VISIBLE);
            binding.btnTemplate.setText(mInAppMessage.getActionData().getBtnText());
            if (mInAppMessage.getActionData().getButtonTextColor() != null && !mInAppMessage.getActionData().getButtonTextColor().equals("")) {
                try {
                    binding.btnTemplate.setTextColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getButtonTextColor(), android.graphics.Color.BLACK));
                } catch (Exception e) {
                    Log.w(LOG_TAG, "Could not parse the data given for button text color\nSetting the default value.");
                    e.printStackTrace();
                    binding.btnTemplate.setTextColor(getResources().getColor(R.color.black));
                }
            } else {
                binding.btnTemplate.setTextColor(getResources().getColor(R.color.black));
            }
            if (mInAppMessage.getActionData().getButtonColor() != null && !mInAppMessage.getActionData().getButtonColor().equals("")) {
                try {
                    binding.btnTemplate.setBackgroundColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getButtonColor(), android.graphics.Color.BLACK));
                } catch (Exception e) {
                    Log.w(LOG_TAG, "Could not parse the data given for button color\nSetting the default value.");
                    e.printStackTrace();
                }
            }

            binding.btnTemplate.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (npsType == NpsType.NONE) {
                        Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                        if (buttonCallback != null) {
                            Visilabs.CallAPI().setInAppButtonInterface(null);
                            buttonCallback.onPress(mInAppMessage.getActionData().getAndroidLnk());
                        } else {
                            if (mInAppMessage.getActionData().getMsgType() == InAppActionType.IMAGE_TEXT_BUTTON) {
                                if (VisilabsConstant.BUTTON_LINK.equals(mInAppMessage.getActionData().getButtonFunction())) {
                                    if (mInAppMessage.getActionData().getAndroidLnk() != null && mInAppMessage.getActionData().getAndroidLnk().length() > 0) {
                                        try {
                                            Intent viewIntent = new Intent(Intent.ACTION_VIEW, StringUtils.getURIfromUrlString(mInAppMessage.getActionData().getAndroidLnk()));
                                            startActivity(viewIntent);

                                        } catch (final Exception e) {
                                            Log.i("Visilabs", "User doesn't have an activity for notification URI");
                                        }
                                    }
                                } else {
                                    AppUtils.goToNotificationSettings(getApplicationContext());
                                }
                            } else {
                                if (mInAppMessage.getActionData().getAndroidLnk() != null && mInAppMessage.getActionData().getAndroidLnk().length() > 0) {
                                    try {
                                        Intent viewIntent = new Intent(Intent.ACTION_VIEW, StringUtils.getURIfromUrlString(mInAppMessage.getActionData().getAndroidLnk()));
                                        startActivity(viewIntent);

                                    } catch (final Exception e) {
                                        Log.i("Visilabs", "User doesn't have an activity for notification URI");
                                    }
                                }
                            }
                        }
                        VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                        finish();
                    } else {
                        if (isRatingEntered()) {
                            Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                            if (buttonCallback != null) {
                                Visilabs.CallAPI().setInAppButtonInterface(null);
                                buttonCallback.onPress(mInAppMessage.getActionData().getAndroidLnk());
                            } else {
                                if (mInAppMessage.getActionData().getAndroidLnk() != null && mInAppMessage.getActionData().getAndroidLnk().length() > 0) {
                                    try {
                                        Intent viewIntent = new Intent(Intent.ACTION_VIEW, StringUtils.getURIfromUrlString(mInAppMessage.getActionData().getAndroidLnk()));
                                        startActivity(viewIntent);

                                    } catch (final Exception e) {
                                        Log.i("Visilabs", "User doesn't have an activity for notification URI");
                                    }
                                }
                            }
                            VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                            finish();
                        }
                    }
                }
            });
        }
    }

    private void setupSecondButton() {
        binding.btnTemplateSecond.setVisibility(View.VISIBLE);
        binding.btnTemplateSecond.setTypeface(mInAppMessage.getActionData().getSecondButtonFontFamily(this));
        binding.btnTemplateSecond.setText(mInAppMessage.getActionData().getSecondButtonText());
        if (mInAppMessage.getActionData().getSecondButtonTextColor() != null && !mInAppMessage.getActionData().getSecondButtonTextColor().isEmpty()) {
            try {
                binding.btnTemplateSecond.setTextColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getSecondButtonTextColor(), android.graphics.Color.BLACK));
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for second button text color");
                e.printStackTrace();
                binding.btnTemplateSecond.setTextColor(getResources().getColor(R.color.black));
            }
        } else {
            binding.btnTemplateSecond.setTextColor(getResources().getColor(R.color.black));
        }
        if (mInAppMessage.getActionData().getSecondButtonColor() != null && !mInAppMessage.getActionData().getSecondButtonColor().isEmpty()) {
            try {
                binding.btnTemplateSecond.setBackgroundColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getSecondButtonColor(), android.graphics.Color.BLACK));
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for second button color");
                e.printStackTrace();
            }
        }

        binding.btnTemplateSecond.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                if (buttonCallback != null) {
                    Visilabs.CallAPI().setInAppButtonInterface(null);
                    buttonCallback.onPress(mInAppMessage.getActionData().getSecondButtonAndroidLink());
                } else {
                    String secondFunction = mInAppMessage.getActionData().getSecondButtonFunction();
                    if (secondFunction != null && secondFunction.equals(VisilabsConstant.BUTTON_LINK)) {
                        if (mInAppMessage.getActionData().getSecondButtonAndroidLink() != null && !mInAppMessage.getActionData().getSecondButtonAndroidLink().isEmpty()) {
                            try {
                                Intent viewIntent = new Intent(Intent.ACTION_VIEW, StringUtils.getURIfromUrlString(mInAppMessage.getActionData().getSecondButtonAndroidLink()));
                                startActivity(viewIntent);
                            } catch (final Exception e) {
                                Log.i(LOG_TAG, "User doesn't have an activity for notification URI");
                            }
                        }
                    } else if (secondFunction != null && secondFunction.equals(VisilabsConstant.BUTTON_REDIRECT)) {
                        AppUtils.goToNotificationSettings(getApplicationContext());
                    } else {
                        if (mInAppMessage.getActionData().getSecondButtonAndroidLink() != null && !mInAppMessage.getActionData().getSecondButtonAndroidLink().isEmpty()) {
                            try {
                                Intent viewIntent = new Intent(Intent.ACTION_VIEW, StringUtils.getURIfromUrlString(mInAppMessage.getActionData().getSecondButtonAndroidLink()));
                                startActivity(viewIntent);
                            } catch (final Exception e) {
                                Log.i(LOG_TAG, "User doesn't have an activity for notification URI");
                            }
                        } else {
                            AppUtils.goToNotificationSettings(getApplicationContext());
                        }
                    }
                }
                VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                finish();
            }
        });
    }

    private void setYoutubeVideo() {
        WebSettings webViewSettings = binding.webViewInapp.getSettings();
        String backgroundColor = mInAppMessage.getActionData().getBackground();
        if (backgroundColor!= null && !backgroundColor.isEmpty()) {
            binding.webViewInapp.setBackgroundColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getBackground(), getResources().getColor(R.color.black)));
        }
        else binding.webViewInapp.setBackgroundColor(getResources().getColor(R.color.black));
        webViewSettings.setJavaScriptEnabled(true);
        webViewSettings.setDomStorageEnabled(true);
        webViewSettings.setSupportZoom(false);
        webViewSettings.setBuiltInZoomControls(false);
        webViewSettings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
            webViewSettings.setMediaPlaybackRequiresUserGesture(false);
        }
        webViewSettings.setAllowContentAccess(true);
        webViewSettings.setAllowFileAccess(true);
        webViewSettings.setAllowFileAccessFromFileURLs(true);
        webViewSettings.setAllowUniversalAccessFromFileURLs(true);

        binding.webViewInapp.setWebChromeClient(new WebChromeClient());

        String urlString = mInAppMessage.getActionData().getVideoUrl();
        String videoId = extractVideoId(urlString);
        String html = "<div class=\"iframe-container\">\n" +
                " <div id=\"player\"></div>\n" +
                "</div>\n" +
                "<script>\n" +
                " var tag = document.createElement('script');\n" +
                " tag.src = \"https://www.youtube.com/iframe_api\";\n" +
                " var firstScriptTag = document.getElementsByTagName('script')[0];\n" +
                " firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);\n" +
                " var player;\n" +
                " var isPlaying = true;\n" +
                " function onYouTubeIframeAPIReady() {\n" +
                " player = new YT.Player('player', {\n" +
                " width: '100%',\n" +
                " videoId: '" + videoId + "',\n" +
                " playerVars: { 'autoplay': 1, 'playsinline': 1 , 'rel': 0 },\n" +
                " events: {\n" +
                " 'onReady': function(event) {\n" +
                " event.target.playVideo();\n" +
                " }\n" +
                " }\n" +
                " });\n" +
                " }\n" +
                " function watchPlayingState() {\n" +
                " if (isPlaying) {\n" +
                " player.playVideo();\n" +
                " } else {\n" +
                " player.pauseVideo();\n" +
                " }\n" +
                " }\n" +
                "</script>";

        binding.webViewInapp.loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "UTF-8", null);
    }

    private String extractVideoId(String videoUrl) {
        String videoId = null;
        if (videoUrl != null && videoUrl.trim().length() > 0) {
            String[] split = videoUrl.split("v=");
            if (split.length > 1) {
                videoId = split[1];
                int ampersandPosition = videoId.indexOf('&');
                if (ampersandPosition != -1) {
                    videoId = videoId.substring(0, ampersandPosition);
                }
            }
        }
        return videoId;
    }



    private boolean isRatingEntered() {
        boolean result = false;
        switch (npsType) {
            case NPS: {
                if (binding.ratingBar.getRating() != 0) {
                    result = true;
                }
                break;
            }
            case SMILE_RATING: {
                result = true; // Since the default is "GREAT", no need to check if the user chose something.
                break;
            }
            case NPS_WITH_NUMBERS: {
                if (binding.npsWithNumbersView.getSelectedRate() != 0) {
                    result = true;
                }
                break;
            }
        }
        return result;
    }

    private void setNpsSecondPopUpButton() {
        binding.btnTemplate.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
        binding.btnTemplate.setVisibility(View.VISIBLE);
        binding.btnTemplate.setText(mInAppMessage.getActionData().getBtnText());
        if (mInAppMessage.getActionData().getButtonTextColor() != null && !mInAppMessage.getActionData().getButtonTextColor().equals("")) {
            try {
                binding.btnTemplate.setTextColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getButtonTextColor(), android.graphics.Color.BLACK));
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for button text color\nSetting the default value.");
                e.printStackTrace();
                binding.btnTemplate.setTextColor(getResources().getColor(R.color.black));
            }
        } else {
            binding.btnTemplate.setTextColor(getResources().getColor(R.color.black));
        }
        if (mInAppMessage.getActionData().getButtonColor() != null && !mInAppMessage.getActionData().getButtonColor().equals("")) {
            try {
                binding.btnTemplate.setBackgroundColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getButtonColor(), android.graphics.Color.BLACK));
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for button color\nSetting the default value.");
                e.printStackTrace();
            }
        }

        binding.btnTemplate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                releasePlayer();
                if (binding.ratingBar.getRating() != 0) {
                    if (secondPopUpType == NpsSecondPopUpType.FEEDBACK_FORM) {
                        if (isRatingAboveThreshold()) {
                            Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                            VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                            finish();
                        } else {
                            setupSecondPopUp();
                        }
                    } else {
                        setupSecondPopUp();
                    }
                }
            }
        });
    }

    private boolean isRatingAboveThreshold() {
        float rating = binding.ratingBar.getRating();
        float minPoint = InAppSafeUtils.parseFloat(mInAppMessage.getActionData().getSecondPopupFeecbackFormMinPoint(), Float.NaN);
        if (!Float.isNaN(minPoint)) {
            return rating >= minPoint;
        }
        else {
            return true;
        }
    }

    private void setupSecondPopUp() {
        isNpsSecondPopupActivated = true;
        bindingSecondPopUp = NpsSecondPopUpBinding.inflate(getLayoutInflater());
        setContentView(bindingSecondPopUp.getRoot());
        if (mInAppMessage.getActionData().getBackground() != null && !mInAppMessage.getActionData().getBackground().equals("")) {
            try {
                bindingSecondPopUp.container.setBackgroundColor(InAppSafeUtils.parseColor(mInAppMessage.getActionData().getBackground(), android.graphics.Color.BLACK));
            } catch (Exception e) {
                Log.w(LOG_TAG, "Could not parse the data given for background color\nSetting the default value.");
                e.printStackTrace();
            }
        }
        switch (secondPopUpType) {
            case IMAGE_TEXT_BUTTON: {
                bindingSecondPopUp.commentBox.setVisibility(View.GONE);
                bindingSecondPopUp.imageView2.setVisibility(View.GONE);
                bindingSecondPopUp.secondVideoView2.setVisibility(View.GONE);
                if (mInAppMessage.getActionData().getPromotionCode() != null &&
                        !mInAppMessage.getActionData().getPromotionCode().isEmpty()) {
                    InAppSafeUtils.setBackgroundColor(bindingSecondPopUp.couponContainer,
                            mInAppMessage.getActionData().getPromoCodeBackgroundColor());
                    bindingSecondPopUp.couponCode.setText(mInAppMessage.getActionData().getPromotionCode());
                    InAppSafeUtils.setTextColor(bindingSecondPopUp.couponCode,
                            mInAppMessage.getActionData().getPromoCodeTextColor());
                    bindingSecondPopUp.couponContainer.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            ClipboardManager clipboard = (ClipboardManager) getApplicationContext().getSystemService(Context.CLIPBOARD_SERVICE);
                            ClipData clip = com.visilabs.util.ClipboardUtils.newSensitivePlainText(getString(R.string.coupon_code), mInAppMessage.getActionData().getPromotionCode());
                            clipboard.setPrimaryClip(clip);
                            Toast.makeText(getApplicationContext(), getString(R.string.copied_to_clipboard), Toast.LENGTH_LONG).show();

                            bindingSecondPopUp.couponCode.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.checked_mark, 0);
                            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    bindingSecondPopUp.couponCode.setCompoundDrawablesWithIntrinsicBounds(0, 0, R.drawable.content_copy_24, 0);
                                }
                            }, 2000);
                        }
                    });
                } else {
                    bindingSecondPopUp.couponContainer.setVisibility(View.GONE);
                }
                break;
            }
            case IMAGE_TEXT_BUTTON_IMAGE: {
                bindingSecondPopUp.commentBox.setVisibility(View.GONE);
                bindingSecondPopUp.couponContainer.setVisibility(View.GONE);
                if (mInAppMessage.getActionData().getSecondPopupImg2() != null &&
                        !mInAppMessage.getActionData().getSecondPopupImg2().isEmpty()) {
                    bindingSecondPopUp.imageView2.setVisibility(View.VISIBLE);
                    bindingSecondPopUp.secondVideoView2.setVisibility(View.GONE);
                    if (AppUtils.isAnImage(mInAppMessage.getActionData().getSecondPopupImg2())) {
                        Picasso.get().load(mInAppMessage.getActionData().getSecondPopupImg2())
                                .into(bindingSecondPopUp.imageView2);
                    } else {
                        Glide.with(this)
                                .load(mInAppMessage.getActionData().getSecondPopupImg2())
                                .into(bindingSecondPopUp.imageView2);
                    }
                } else {
                    bindingSecondPopUp.imageView2.setVisibility(View.GONE);
                    if (mInAppMessage.getActionData().getSecondPopupVideoUrl2() != null &&
                            !mInAppMessage.getActionData().getSecondPopupVideoUrl2().isEmpty()) {
                        bindingSecondPopUp.secondVideoView2.setVisibility(View.VISIBLE);
                        try {
                            player2 = new androidx.media3.exoplayer.ExoPlayer.Builder(this).build();
                            bindingSecondPopUp.secondVideoView2.setPlayer(player2);
                            MediaItem mediaItem = MediaItem.fromUri(mInAppMessage.getActionData().getSecondPopupVideoUrl2());
                            player2.setMediaItem(mediaItem);
                            player2.prepare();
                            player2.setPlayWhenReady(true);
                        } catch (Throwable throwable) {
                            player2 = null;
                            bindingSecondPopUp.secondVideoView2.playWithPlatformPlayer(
                                    mInAppMessage.getActionData().getSecondPopupVideoUrl2());
                            Log.w(LOG_TAG, "Could not initialize the media3 player, playing the video with the platform player.", throwable);
                        }
                    } else {
                        bindingSecondPopUp.secondVideoView2.setVisibility(View.GONE);
                        releasePlayer();
                    }

                }
                break;
            }
            case FEEDBACK_FORM: {
                bindingSecondPopUp.imageView2.setVisibility(View.GONE);
                bindingSecondPopUp.secondVideoView2.setVisibility(View.GONE);
                bindingSecondPopUp.couponContainer.setVisibility(View.GONE);
                break;
            }
            default: {
                VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                finish();
                break;
            }
        }
        binding.ibClose.setVisibility(View.GONE);
        if ("backgroundclick".equals(mInAppMessage.getActionData().getCloseEventTrigger())) {
            bindingSecondPopUp.closeButton.setVisibility(View.GONE);
            this.setFinishOnTouchOutside(true);
        } else {
            this.setFinishOnTouchOutside(!"closebutton".equals(mInAppMessage.getActionData().getCloseEventTrigger()));
            bindingSecondPopUp.closeButton.setBackgroundResource(getCloseIcon());
            bindingSecondPopUp.closeButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                    finish();
                }
            });
        }
        if (mInAppMessage.getActionData().getSecondPopupImg1() != null &&
                !mInAppMessage.getActionData().getSecondPopupImg1().isEmpty()) {
            bindingSecondPopUp.imageView.setVisibility(View.VISIBLE);
            bindingSecondPopUp.secondVideoView.setVisibility(View.GONE);
            if (AppUtils.isAnImage(mInAppMessage.getActionData().getSecondPopupImg1())) {
                Picasso.get().load(mInAppMessage.getActionData().getSecondPopupImg1())
                        .into(bindingSecondPopUp.imageView);
            } else {
                Glide.with(this)
                        .load(mInAppMessage.getActionData().getSecondPopupImg1())
                        .into(bindingSecondPopUp.imageView);
            }
        } else {
            bindingSecondPopUp.imageView.setVisibility(View.GONE);
            if (mInAppMessage.getActionData().getSecondPopupVideoUrl1() != null &&
                    !mInAppMessage.getActionData().getSecondPopupVideoUrl1().isEmpty()) {
                bindingSecondPopUp.secondVideoView.setVisibility(View.VISIBLE);
                try {
                    player = new androidx.media3.exoplayer.ExoPlayer.Builder(this).build();
                    bindingSecondPopUp.secondVideoView.setPlayer(player);
                    MediaItem mediaItem = MediaItem.fromUri(mInAppMessage.getActionData().getSecondPopupVideoUrl1());
                    player.setMediaItem(mediaItem);
                    player.prepare();
                } catch (Throwable throwable) {
                    player = null;
                    bindingSecondPopUp.secondVideoView.playWithPlatformPlayer(
                            mInAppMessage.getActionData().getSecondPopupVideoUrl1());
                    Log.w(LOG_TAG, "Could not initialize the media3 player, playing the video with the platform player.", throwable);
                }
                startPlayer();
            } else {
                bindingSecondPopUp.secondVideoView.setVisibility(View.GONE);
                releasePlayer();
            }

        }
        bindingSecondPopUp.titleView.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
        bindingSecondPopUp.titleView.setText(InAppSafeUtils.replaceNewLines(mInAppMessage.getActionData().getSecondPopupMsgTitle()));
        InAppSafeUtils.setTextColor(bindingSecondPopUp.titleView, mInAppMessage.getActionData().getMsgTitleColor());
        bindingSecondPopUp.bodyTextView.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
        bindingSecondPopUp.bodyTextView.setText(InAppSafeUtils.replaceNewLines(mInAppMessage.getActionData().getSecondPopupMsgBody()));
        InAppSafeUtils.setTextColor(bindingSecondPopUp.bodyTextView, mInAppMessage.getActionData().getMsgBodyColor());
        bindingSecondPopUp.bodyTextView.setTextSize(InAppSafeUtils.parseFloat(mInAppMessage.getActionData().getSecondPopupMsgBodyTextSize(), 4f) + 8);
        bindingSecondPopUp.button.setTypeface(mInAppMessage.getActionData().getFontFamily(this));
        bindingSecondPopUp.button.setText(mInAppMessage.getActionData().getSecondPopupBtnText());
        InAppSafeUtils.setTextColor(bindingSecondPopUp.button, mInAppMessage.getActionData().getButtonTextColor());
        InAppSafeUtils.setBackgroundColor(bindingSecondPopUp.button, mInAppMessage.getActionData().getButtonColor());
        bindingSecondPopUp.button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getNpsSecondPopupRateReport());
                isNpsSecondPopupButtonClicked = true;
                if (buttonCallback != null) {
                    Visilabs.CallAPI().setInAppButtonInterface(null);
                    buttonCallback.onPress(mInAppMessage.getActionData().getAndroidLnk());
                } else {
                    if (mInAppMessage.getActionData().getAndroidLnk() != null &&
                            !mInAppMessage.getActionData().getAndroidLnk().isEmpty()) {
                        try {
                            Intent viewIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(
                                    mInAppMessage.getActionData().getAndroidLnk()));
                            viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(viewIntent);
                        } catch (Exception e) {
                            Log.e(LOG_TAG, "The link is not formatted properly!");
                        }
                    } else {
                        Log.e(LOG_TAG, "The link is empty or not in a proper format!");
                    }
                }
                VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                finish();
            }
        });
    }

    private void setPromotionCode() {
        if (!StringUtils.isNullOrWhiteSpace(mInAppMessage.getActionData().getPromotionCode())
                && !StringUtils.isNullOrWhiteSpace(mInAppMessage.getActionData().getPromoCodeBackgroundColor())
                && !StringUtils.isNullOrWhiteSpace(mInAppMessage.getActionData().getPromoCodeTextColor())) {
            binding.llCouponContainer.setVisibility(View.VISIBLE);
            InAppSafeUtils.setBackgroundColor(binding.llCouponContainer, mInAppMessage.getActionData().getPromoCodeBackgroundColor());
            binding.tvCouponCode.setText(mInAppMessage.getActionData().getPromotionCode());
            InAppSafeUtils.setTextColor(binding.tvCouponCode, mInAppMessage.getActionData().getPromoCodeTextColor());
            binding.llCouponContainer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ClipboardManager clipboard = (ClipboardManager) getApplicationContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = com.visilabs.util.ClipboardUtils.newSensitivePlainText(getString(R.string.coupon_code), mInAppMessage.getActionData().getPromotionCode());
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(getApplicationContext(), getString(R.string.copied_to_clipboard), Toast.LENGTH_LONG).show();
                    
                    if (binding.llCouponContainer.getChildCount() > 1 && binding.llCouponContainer.getChildAt(1) instanceof android.widget.ImageView) {
                        final android.widget.ImageView copyIcon = (android.widget.ImageView) binding.llCouponContainer.getChildAt(1);
                        copyIcon.setBackgroundResource(R.drawable.checked_mark);
                        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                copyIcon.setBackgroundResource(R.drawable.content_copy_24);
                            }
                        }, 2000);
                    }

                    if ("copy_close".equals(mInAppMessage.getActionData().getmPromoCodeCopyButtonFunction())) {
                        finish();
                    }
                }
            });
        } else {
            binding.llCouponContainer.setVisibility(View.GONE);
        }
    }

    private String getRateReport() {
        switch (mInAppMessage.getActionData().getMsgType()) {
            case SMILE_RATING:
                return "OM.s_point=" + binding.smileRating.getRating() + "&OM.s_cat=" + mInAppMessage.getActionData().getMsgType() + "&OM.s_page=act-" + mInAppMessage.getActId();

            case NPS:

            case NPS_AND_SECOND_POP_UP:
                return "OM.s_point=" + binding.ratingBar.getRating() + "&OM.s_cat=" + mInAppMessage.getActionData().getMsgType() + "&OM.s_page=act-" + mInAppMessage.getActId();

            case NPS_WITH_NUMBERS:
                return "OM.s_point=" + binding.npsWithNumbersView.getSelectedRate() + "&OM.s_cat=" + mInAppMessage.getActionData().getMsgType() + "&OM.s_page=act-" + mInAppMessage.getActId();
        }

        return "";
    }

    private String getNpsSecondPopupRateReport() {
        switch (secondPopUpType) {
            case IMAGE_TEXT_BUTTON:

            case IMAGE_TEXT_BUTTON_IMAGE: {
                return "OM.s_point=" + binding.ratingBar.getRating() + "&OM.s_cat=" + mInAppMessage.getActionData().getMsgType()
                        + "&OM.s_page=act-" + mInAppMessage.getActId() +
                        "&OM.btn_title=" + "Android Link Yonlendirme" +
                        "&OM.btn_source=" + "OM.act-" + mInAppMessage.getActId();
            }

            case FEEDBACK_FORM: {
                Toast.makeText(this, getString(R.string.feedback_toast), Toast.LENGTH_SHORT).show();
                return "OM.s_point=" + binding.ratingBar.getRating() + "&OM.s_cat=" + mInAppMessage.getActionData().getMsgType()
                        + "&OM.s_page=act-" + mInAppMessage.getActId() + "&OM.s_feed=" +
                        bindingSecondPopUp.commentBox.getText().toString();
            }
            default: {
                return "OM.s_point=" + binding.ratingBar.getRating() + "&OM.s_cat=" + mInAppMessage.getActionData().getMsgType()
                        + "&OM.s_page=act-" + mInAppMessage.getActId();
            }
        }
    }


    public void setCloseButton() {

        if (mInAppMessage.getActionData().getCloseEventTrigger() != null) {
            if (mInAppMessage.getActionData().getCloseEventTrigger().equals("backgroundclick")) {
                binding.ibClose.setVisibility(View.GONE);
                this.setFinishOnTouchOutside(true);
            } else {
                this.setFinishOnTouchOutside(!mInAppMessage.getActionData().getCloseEventTrigger().equals("closebutton"));
                binding.ibClose.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);

                        finish();
                    }
                });

                binding.ibClose.setBackgroundResource(getCloseIcon());
            }
        } else {
            this.setFinishOnTouchOutside(true);
            binding.ibClose.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);

                    finish();
                }
            });

            binding.ibClose.setBackgroundResource(getCloseIcon());
        }
    }

    void showNps() {

        binding.ratingBar.setVisibility(View.VISIBLE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            binding.ratingBar.setProgressTintList(ColorStateList.valueOf(ContextCompat.getColor(getApplicationContext(), R.color.yellow)));
        }
    }

    void showSmileRating() {
        binding.smileRating.setVisibility(View.VISIBLE);
    }

    void showNpsWithNumbers() {
        binding.npsWithNumbersView.setVisibility(View.VISIBLE);
        String[] numberColors = mInAppMessage.getActionData().getNumberColors();
        int[] colors;
        if (numberColors == null || numberColors.length == 0) {
            colors = new int[]{Color.LTGRAY, Color.DKGRAY};
        } else {
            colors = new int[numberColors.length];
            for (int i = 0; i < numberColors.length; i++) {
                colors[i] = InAppSafeUtils.parseColor(numberColors[i], Color.GRAY);
            }
        }
        binding.npsWithNumbersView.setColors(colors);
    }

    private int getCloseIcon() {

        if ("white".equals(mInAppMessage.getActionData().getCloseButtonColor())) {
            return R.drawable.ic_close_white_24dp;
        }
        return R.drawable.ic_close_black_24dp;
    }

    private boolean isShowingInApp() {

        if (mUpdateDisplayState == null) {
            return false;
        }

        return InAppNotificationState.TYPE.equals(
                mUpdateDisplayState.getDisplayState().getType()
        );


    }

    private boolean isShowingNpsInApp() {
        ActionData actionData = mInAppMessage.getActionData();
        return !(actionData.getMsgType() == InAppActionType.NPS_WITH_NUMBERS && "inline".equals(actionData.getDisplayType()));
    }

    @Override
    public void onSmileySelected(@BaseRating.Smiley int smiley, boolean reselected) {
        switch (smiley) {
            case SmileRating.BAD:
                Log.i("VL", "Bad");
                break;
            case SmileRating.GOOD:
                Log.i("VL", "Good");
                break;
            case SmileRating.GREAT:
                Log.i("VL", "Great");
                break;
            case SmileRating.OKAY:
                Log.i("VL", "Okay");
                break;
            case SmileRating.TERRIBLE:
                Log.i("VL", "Terrible");
                break;
            case SmileRating.NONE:
                Log.i("VL", "None");
                break;
        }
    }

    @Override
    public void onRatingSelected(int level, boolean reselected) {
        Log.i("VL", "Rated as: " + level + " - " + reselected);
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releasePlayer();
        if (mInAppMessage != null) {
            if (mIsRotation) {
                mIsRotation = false;
            } else {
                VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
            }
            if (mInAppMessage.getActionData() != null && mInAppMessage.getActionData().getMsgType() == InAppActionType.NPS_AND_SECOND_POP_UP) {
                if (!isNpsSecondPopupButtonClicked && isNpsSecondPopupActivated && Visilabs.CallAPI() != null) {
                    Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                }
            }
        }
    }

    private void setupInitialViewCarousel() {
        if ("backgroundclick".equals(mInAppMessage.getActionData().getCloseEventTrigger())) {
            bindingCarousel.carouselCloseButton.setVisibility(View.GONE);
            this.setFinishOnTouchOutside(true);
        } else {
            this.setFinishOnTouchOutside(!"closebutton".equals(mInAppMessage.getActionData().getCloseEventTrigger()));
            bindingCarousel.carouselCloseButton.setBackgroundResource(getCloseIcon());
            bindingCarousel.carouselCloseButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                    finish();
                }
            });
        }
        for (int i = 0; i < mCarouselItems.size(); i++) {
            View view = new View(getApplicationContext());
            view.setBackgroundResource(R.drawable.dot_indicator_default);
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(
                    40, 40);
            layoutParams.setMargins(10, 0, 10, 0);
            view.setLayoutParams(layoutParams);
            bindingCarousel.dotIndicator.addView(view);
        }
        setupViewCarousel();
    }

    private void setupViewCarousel() {
        bindingCarousel.carouselImage.setVisibility(View.VISIBLE);
        bindingCarousel.carouselTitle.setVisibility(View.VISIBLE);
        bindingCarousel.carouselBodyText.setVisibility(View.VISIBLE);
        bindingCarousel.carouselButton.setVisibility(View.VISIBLE);
        bindingCarousel.background.setVisibility(View.VISIBLE);
        bindingCarousel.couponContainer.setVisibility(View.VISIBLE);

        for (int i = 0; i < mCarouselItems.size(); i++) {
            if (i == mCarouselPosition) {
                bindingCarousel.dotIndicator.getChildAt(i).setBackgroundResource(R.drawable.dot_indicator_selected);
            } else {
                bindingCarousel.dotIndicator.getChildAt(i).setBackgroundResource(R.drawable.dot_indicator_default);
            }
        }

        setupCarouselItem(mCarouselPosition);
    }

    private boolean isLastCarousel() {
        return mCarouselPosition == mCarouselItems.size() - 1;
    }

    private boolean isFirstCarousel() {
        return mCarouselPosition == 0;
    }

    private void cacheResources() {
        if (mIsCarousel) {
            for (int i = 0; i < mCarouselItems.size(); i++) {
                if (mCarouselItems.get(i).getImage() != null && !mCarouselItems.get(i).getImage().isEmpty()) {
                    if (AppUtils.isAnImage(mCarouselItems.get(i).getImage())) {
                        Picasso.get().
                                load(mCarouselItems.get(i).getImage()).fetch();
                    }
                }
                if (mCarouselItems.get(i).getBackgroundImage() != null && !mCarouselItems.get(i).getBackgroundImage().isEmpty()) {
                    if (AppUtils.isAnImage(mCarouselItems.get(i).getBackgroundImage())) {
                        Picasso.get().
                                load(mCarouselItems.get(i).getBackgroundImage()).fetch();
                    }
                }
            }
        } else {
            if (mInAppMessage.getActionData().getImg() != null &&
                    !mInAppMessage.getActionData().getImg().isEmpty()) {
                if (AppUtils.isAnImage(mInAppMessage.getActionData().getImg())) {
                    Picasso.get().load(mInAppMessage.getActionData().getImg()).fetch();
                }
            }
            if (mInAppMessage.getActionData().getMsgType() == InAppActionType.NPS_AND_SECOND_POP_UP) {
                if (mInAppMessage.getActionData().getSecondPopupImg1() != null &&
                        !mInAppMessage.getActionData().getSecondPopupImg1().isEmpty()) {
                    if (AppUtils.isAnImage(mInAppMessage.getActionData().getSecondPopupImg1())) {
                        Picasso.get().load(mInAppMessage.getActionData().getSecondPopupImg1()).fetch();
                    }
                }
                if (mInAppMessage.getActionData().getSecondPopupImg2() != null &&
                        !mInAppMessage.getActionData().getSecondPopupImg2().isEmpty()) {
                    if (AppUtils.isAnImage(mInAppMessage.getActionData().getSecondPopupImg2())) {
                        Picasso.get().load(mInAppMessage.getActionData().getSecondPopupImg2()).fetch();
                    }
                }
            }
        }

        if (mInAppMessage.getActionData().getVideoUrl() != null && !mInAppMessage.getActionData().getVideoUrl().equals("")) {
            String videoUrl = mInAppMessage.getActionData().getVideoUrl();
            if (videoUrl!= null && !videoUrl.isEmpty()) {
                if (videoUrl.toLowerCase().contains("youtube.com") || videoUrl.toLowerCase().contains("youtu.be")) {
                    setYoutubeVideo();
                }
                else {
                    initializePlayer();

                }

            }

        }

    }

    private void initializePlayer() {
        if (!mIsCarousel) {
            try {
                player = new androidx.media3.exoplayer.ExoPlayer.Builder(this).build();
                binding.videoView.setPlayer(player);
                MediaItem mediaItem = MediaItem.fromUri(mInAppMessage.getActionData().getVideoUrl());
                player.setMediaItem(mediaItem);
                player.prepare();
            } catch (Throwable throwable) {
                player = null;
                binding.videoView.playWithPlatformPlayer(mInAppMessage.getActionData().getVideoUrl());
                Log.w(LOG_TAG, "Could not initialize the media3 player, playing the video with the platform player.", throwable);
            }
        }
    }

    private void startPlayer() {
        if (player != null) {
            player.setPlayWhenReady(true);
        }
    }

    private void releasePlayer() {
        if (player != null) {
            player.release();
            player = null;
        }
        if (player2 != null) {
            player2.release();
            player2 = null;
        }
    }


    private void setupCarouselItem(int position) {
        if (mCarouselItems.get(position).getBackgroundImage() != null &&
                !mCarouselItems.get(position).getBackgroundImage().isEmpty()) {
            Picasso.get().
                    load(mCarouselItems.get(position).getBackgroundImage())
                    .into(bindingCarousel.background);
        } else {
            bindingCarousel.background.setVisibility(View.GONE);
            String backgroundColor =mCarouselItems.get(position).getBackgroundColor();
            if (backgroundColor != null &&
                    !backgroundColor.isEmpty()) {
                bindingCarousel.background.setVisibility(View.GONE);
                InAppSafeUtils.setBackgroundColor(bindingCarousel.carouselContainer,
                        mCarouselItems.get(position).getBackgroundColor());
            }
        }
        if (mCarouselItems.get(position).getImage() != null && !mCarouselItems.get(position).getImage().isEmpty()) {
            bindingCarousel.carouselImage.setVisibility(View.VISIBLE);
            bindingCarousel.carouselVideo.setVisibility(View.GONE);
            if (AppUtils.isAnImage(mCarouselItems.get(position).getImage())) {
                Picasso.get().
                        load(mCarouselItems.get(position).getImage())
                        .into(bindingCarousel.carouselImage);
            } else {
                Glide.with(this)
                        .load(mCarouselItems.get(position).getImage())
                        .into(bindingCarousel.carouselImage);
            }
        } else {
            bindingCarousel.carouselImage.setVisibility(View.GONE);
            if (mCarouselItems.get(position).getVideoUrl() != null && !mCarouselItems.get(position).getVideoUrl().isEmpty()) {
                bindingCarousel.carouselVideo.setVisibility(View.VISIBLE);
                try {
                    player = new androidx.media3.exoplayer.ExoPlayer.Builder(this).build();
                    bindingCarousel.carouselVideo.setPlayer(player);
                    MediaItem mediaItem = MediaItem.fromUri(mCarouselItems.get(position).getVideoUrl());
                    player.setMediaItem(mediaItem);
                    player.prepare();
                } catch (Throwable throwable) {
                    player = null;
                    bindingCarousel.carouselVideo.playWithPlatformPlayer(mCarouselItems.get(position).getVideoUrl());
                    Log.w(LOG_TAG, "Could not initialize the media3 player, playing the video with the platform player.", throwable);
                }
                startPlayer();
            } else {
                bindingCarousel.carouselVideo.setVisibility(View.GONE);
                releasePlayer();
            }
        }

        String titleColor = mCarouselItems.get(position).getTitleColor();
        if (mCarouselItems.get(position).getTitle() != null &&
                !mCarouselItems.get(position).getTitle().isEmpty()) {
            bindingCarousel.carouselTitle.setText(mCarouselItems.get(position).getTitle().replace("\\n", "\n"));
            InAppSafeUtils.setTextColor(bindingCarousel.carouselTitle, titleColor);
            bindingCarousel.carouselTitle.setTextSize(
                    InAppSafeUtils.parseFloat(mCarouselItems.get(position).getTitleTextsize(), 4f) + 12);
            bindingCarousel.carouselTitle.setTypeface(mCarouselItems.get(position).getTitleFontFamily(this));
        } else {
            bindingCarousel.carouselTitle.setVisibility(View.GONE);
        }
        String bodyColor = mCarouselItems.get(position).getBodyColor();
        if (mCarouselItems.get(position).getBody() != null &&
                !mCarouselItems.get(position).getBody().isEmpty()) {
            bindingCarousel.carouselBodyText.setText(mCarouselItems.get(position).getBody().replace("\\n", "\n"));
            InAppSafeUtils.setTextColor(bindingCarousel.carouselBodyText, bodyColor);
            bindingCarousel.carouselBodyText.setTextSize(
                    InAppSafeUtils.parseFloat(mCarouselItems.get(position).getBodyTextsize(), 4f) + 8);
            bindingCarousel.carouselBodyText.setTypeface(mCarouselItems.get(position).getBodyFontFamily(this));
        } else {
            bindingCarousel.carouselBodyText.setVisibility(View.GONE);
        }

        if (mCarouselItems.get(position).getPromotionCode() != null &&
                !mCarouselItems.get(position).getPromotionCode().isEmpty()) {
            InAppSafeUtils.setBackgroundColor(bindingCarousel.couponContainer,
                    mCarouselItems.get(position).getPromocodeBackgroundColor());
            bindingCarousel.couponCode.setText(mCarouselItems.get(position).getPromotionCode());
            InAppSafeUtils.setTextColor(bindingCarousel.couponCode, mCarouselItems.get(position).getPromocodeTextColor());
            bindingCarousel.couponContainer.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ClipboardManager clipboard = (ClipboardManager) getApplicationContext().getSystemService(Context.CLIPBOARD_SERVICE);
                    ClipData clip = com.visilabs.util.ClipboardUtils.newSensitivePlainText(getString(R.string.coupon_code), mCarouselItems.get(position).getPromotionCode());
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(getApplicationContext(), getString(R.string.copied_to_clipboard), Toast.LENGTH_LONG).show();

                    if (bindingCarousel.couponContainer.getChildCount() > 1 && bindingCarousel.couponContainer.getChildAt(1) instanceof android.widget.ImageView) {
                        final android.widget.ImageView copyIcon = (android.widget.ImageView) bindingCarousel.couponContainer.getChildAt(1);
                        copyIcon.setBackgroundResource(R.drawable.checked_mark);
                        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                            @Override
                            public void run() {
                                copyIcon.setBackgroundResource(R.drawable.content_copy_24);
                            }
                        }, 2000);
                    }
                }
            });
        } else {
            bindingCarousel.couponContainer.setVisibility(View.GONE);
        }

        String buttonColor =mCarouselItems.get(position).getButtonColor();
        String buttonTextColor = mCarouselItems.get(position).getButtonTextColor();
        if (mCarouselItems.get(position).getButtonText() != null &&
                !mCarouselItems.get(position).getButtonText().isEmpty()) {
            InAppSafeUtils.setBackgroundColor(bindingCarousel.carouselButton, buttonColor);
            bindingCarousel.carouselButton.setText(mCarouselItems.get(position).getButtonText());

            InAppSafeUtils.setTextColor(bindingCarousel.carouselButton, buttonTextColor);
            bindingCarousel.carouselButton.setTextSize(
                    InAppSafeUtils.parseFloat(mCarouselItems.get(position).getButtonTextsize(), 4f) + 12);
            bindingCarousel.carouselButton.setTypeface(mCarouselItems.get(position).getButtonFontFamily(this));
            bindingCarousel.carouselButton.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, getRateReport());
                    if (buttonCallback != null) {
                        Visilabs.CallAPI().setInAppButtonInterface(null);
                        buttonCallback.onPress(mCarouselItems.get(position).getAndroidLnk());
                    } else {
                        try {
                            Intent viewIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(mCarouselItems.get(position).getAndroidLnk()));
                            viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            startActivity(viewIntent);
                        } catch (Exception e) {
                            Log.e(LOG_TAG, "The link is not formatted properly!");
                        }
                    }
                    VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
                    finish();
                }
            });
        } else {
            bindingCarousel.carouselButton.setVisibility(View.GONE);
        }
    }

    private void setupNpsWithMultiplePopup() {
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
        setContentView(R.layout.inapp_nps_with_multiple_popup);
        
        // Find views
        android.widget.RelativeLayout container = findViewById(R.id.container);
        if (container != null) {
            container.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        }
        androidx.cardview.widget.CardView llBack = findViewById(R.id.llBack);
        android.widget.ImageButton ibClose = findViewById(R.id.ibClose);
        
        LinearLayout npsPage1 = findViewById(R.id.nps_page1);
        android.widget.TextView tvTitle = findViewById(R.id.tvTitle);
        android.widget.RatingBar ratingBar = findViewById(R.id.ratingBar);
        android.widget.TextView tvScaleLabel = findViewById(R.id.tvScaleLabel);
        android.widget.Button btnSubmit1 = findViewById(R.id.btnSubmit1);
        
        LinearLayout npsPage2 = findViewById(R.id.nps_page2);
        android.widget.TextView tvTitle2 = findViewById(R.id.tvTitle2);
        android.widget.TextView tvBody2 = findViewById(R.id.tvBody2);
        android.widget.EditText etFeedback = findViewById(R.id.etFeedback);
        android.widget.Button btnBack2 = findViewById(R.id.btnBack2);
        android.widget.Button btnSave2 = findViewById(R.id.btnSave2);
        
        LinearLayout npsPage3 = findViewById(R.id.nps_page3);
        android.widget.ImageView ivImage3 = findViewById(R.id.ivImage3);
        android.widget.TextView tvTitle3 = findViewById(R.id.tvTitle3);
        android.widget.Button btnClose3 = findViewById(R.id.btnClose3);

        ActionData actionData = mInAppMessage.getActionData();

        // Background Color
        if (actionData.getBackground() != null && !actionData.getBackground().isEmpty()) {
            try {
                llBack.setCardBackgroundColor(InAppSafeUtils.parseColor(actionData.getBackground(), android.graphics.Color.BLACK));
            } catch (Exception e) {}
        }
        
        // Close Button
        if (actionData.getCloseEventTrigger() != null && actionData.getCloseEventTrigger().equals("backgroundclick")) {
            ibClose.setVisibility(View.GONE);
            this.setFinishOnTouchOutside(true);
        } else {
            this.setFinishOnTouchOutside(actionData.getCloseEventTrigger() == null || !actionData.getCloseEventTrigger().equals("closebutton"));
            ibClose.setOnClickListener(v -> closeMultiplePopup());
            if ("white".equals(actionData.getCloseButtonColor())) {
                ibClose.setBackgroundResource(R.drawable.ic_close_white_24dp);
            } else {
                ibClose.setBackgroundResource(R.drawable.ic_close_black_24dp);
            }
        }

        // Fonts
        android.graphics.Typeface fontFamily = actionData.getFontFamily(this);

        // ==== PAGE 1 ====
        tvTitle.setTypeface(fontFamily);
        tvTitle.setText(InAppSafeUtils.replaceNewLines(actionData.getMsgTitle()));
        try {
            tvTitle.setTextColor(InAppSafeUtils.parseColor(actionData.getMsgTitleColor(), android.graphics.Color.BLACK));
            tvTitle.setTextSize(Float.parseFloat(actionData.getMsgBodyTextSize()) + 12);
        } catch (Exception e) {}

        tvScaleLabel.setTypeface(fontFamily);
        if (actionData.getMsgBody() != null) {
            tvScaleLabel.setText(actionData.getMsgBody().replace("\\n", "\n"));
        } else {
            tvScaleLabel.setText("");
        }
        
        try {
            if (actionData.getMsgBodyColor() != null && !actionData.getMsgBodyColor().isEmpty()) {
                tvScaleLabel.setTextColor(InAppSafeUtils.parseColor(actionData.getMsgBodyColor(), android.graphics.Color.BLACK));
            }
            if (actionData.getMsgBodyTextSize() != null) {
                tvScaleLabel.setTextSize(Float.parseFloat(actionData.getMsgBodyTextSize()) + 8);
            }
        } catch (Exception e) {}

        ratingBar.setOnRatingBarChangeListener((ratingBar1, rating, fromUser) -> {
            // No longer updating the label with rating text
        });

        btnSubmit1.setTypeface(fontFamily);
        btnSubmit1.setText(actionData.getBtnText() != null ? actionData.getBtnText().replace("\\n", "\n") : "Gönder");
        if (actionData.getButtonTextColor() != null && !actionData.getButtonTextColor().isEmpty()) {
            try {
                btnSubmit1.setTextColor(InAppSafeUtils.parseColor(actionData.getButtonTextColor(), android.graphics.Color.BLACK));
            } catch (Exception e) {}
        }
        if (actionData.getButtonColor() != null && !actionData.getButtonColor().isEmpty()) {
            try {
                btnSubmit1.setBackgroundColor(InAppSafeUtils.parseColor(actionData.getButtonColor(), android.graphics.Color.BLACK));
            } catch (Exception e) {}
        }

        btnSubmit1.setOnClickListener(v -> {
            float rating = ratingBar.getRating();
            if (rating > 0) {
                float minPoint = 0;
                try {
                    if (actionData.getMultiplePopupFeedbackFormMinPoint() != null) {
                        minPoint = Float.parseFloat(actionData.getMultiplePopupFeedbackFormMinPoint());
                    }
                } catch (Exception e) {}
                
                if (rating >= minPoint) {
                    Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, "OM.s_point=" + rating + "&OM.s_cat=" + actionData.getMsgType() + "&OM.s_page=act-" + mInAppMessage.getActId() + "&OM.s_feed=Feedback Sayfası Görüntülenmedi");
                    closeMultiplePopup();
                } else {
                    npsPage1.setVisibility(View.GONE);
                    npsPage2.setVisibility(View.VISIBLE);
                }
            }
        });

        // ==== PAGE 2 ====
        tvTitle2.setTypeface(fontFamily);
        tvTitle2.setText(InAppSafeUtils.replaceNewLines(actionData.getMultiplePopupMsgTitle()));
        try {
            tvTitle2.setTextColor(InAppSafeUtils.parseColor(actionData.getMsgTitleColor(), android.graphics.Color.BLACK));
            tvTitle2.setTextSize(Float.parseFloat(actionData.getMultiplePopupMsgBodyTextSize2()) + 12);
        } catch (Exception e) {}

        tvBody2.setTypeface(fontFamily);
        tvBody2.setText(InAppSafeUtils.replaceNewLines(actionData.getMultiplePopupMsgBody()));
        try {
            tvBody2.setTextColor(InAppSafeUtils.parseColor(actionData.getMsgBodyColor(), android.graphics.Color.BLACK));
            tvBody2.setTextSize(Float.parseFloat(actionData.getMultiplePopupMsgBodyTextSize2()) + 8);
        } catch (Exception e) {}

        btnBack2.setTypeface(fontFamily);
        btnBack2.setText(actionData.getMultiplePopupButtonText3());
        try {
            btnBack2.setTextColor(InAppSafeUtils.parseColor(actionData.getMultiplePopupButtonTextColor3(), android.graphics.Color.BLACK));
            btnBack2.setBackgroundColor(InAppSafeUtils.parseColor(actionData.getMultiplePopupButtonColor3(), android.graphics.Color.BLACK));
        } catch (Exception e) {}
        btnBack2.setOnClickListener(v -> {
            npsPage2.setVisibility(View.GONE);
            npsPage1.setVisibility(View.VISIBLE);
        });

        btnSave2.setTypeface(fontFamily);
        btnSave2.setText(actionData.getMultiplePopupButtonText2());
        try {
            btnSave2.setTextColor(InAppSafeUtils.parseColor(actionData.getMultiplePopupButtonTextColor2(), android.graphics.Color.BLACK));
            btnSave2.setBackgroundColor(InAppSafeUtils.parseColor(actionData.getMultiplePopupButtonColor2(), android.graphics.Color.BLACK));
        } catch (Exception e) {}
        btnSave2.setOnClickListener(v -> {
            String feedback;
            if (!etFeedback.getText().toString().isEmpty()) {
                 feedback = etFeedback.getText().toString();
            } else {
                feedback = "Kullanıcı feedback alanını boş bıraktı";
            }

            Visilabs.CallAPI().trackInAppMessageClick(mInAppMessage, "OM.s_point=" + ratingBar.getRating() + "&OM.s_cat=" + actionData.getMsgType() + "&OM.s_page=act-" + mInAppMessage.getActId() + "&OM.s_feed=" + feedback);
            npsPage2.setVisibility(View.GONE);
            npsPage3.setVisibility(View.VISIBLE);
            
            // If image 3 exists, load it now that it's visible
            if (actionData.getMultiplePopupImage3() != null && !actionData.getMultiplePopupImage3().isEmpty()) {
                ivImage3.setVisibility(View.VISIBLE);
                if (AppUtils.isAnImage(actionData.getMultiplePopupImage3())) {
                    Picasso.get().load(actionData.getMultiplePopupImage3()).into(ivImage3);
                } else {
                    Glide.with(this).load(actionData.getMultiplePopupImage3()).into(ivImage3);
                }
            } else {
                ivImage3.setVisibility(View.GONE);
            }
        });

        // ==== PAGE 3 ====
        tvTitle3.setTypeface(fontFamily);
        tvTitle3.setText(InAppSafeUtils.replaceNewLines(actionData.getMultiplePopupMsgTitle3()));
        try {
            tvTitle3.setTextColor(InAppSafeUtils.parseColor(actionData.getMsgTitleColor(), android.graphics.Color.BLACK));
            tvTitle3.setTextSize(Float.parseFloat(actionData.getMsgBodyTextSize()) + 12);
        } catch (Exception e) {}

        btnClose3.setTypeface(fontFamily);
        btnClose3.setText(actionData.getMultiplePopupButtonText4());
        try {
            btnClose3.setTextColor(InAppSafeUtils.parseColor(actionData.getMultiplePopupButtonTextColor4(), android.graphics.Color.BLACK));
            btnClose3.setBackgroundColor(InAppSafeUtils.parseColor(actionData.getMultiplePopupButtonColor4(), android.graphics.Color.BLACK));
        } catch (Exception e) {}
        btnClose3.setOnClickListener(v -> closeMultiplePopup());
    }

    private void closeMultiplePopup() {
        VisilabsUpdateDisplayState.releaseDisplayState(mIntentId);
        finish();
    }
}