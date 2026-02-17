package com.example.myqm;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/**
 * 基础Fragment - 自动应用字体大小设置
 */
public class BaseFragment extends Fragment {
    
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // 在视图创建后应用字体大小
        if (view != null) {
            view.post(() -> {
                FontSizeHelper.applyFontSizeToView(view);
            });
        }
    }
    
    @Override
    public void onResume() {
        super.onResume();
        // 在resume时也应用字体大小，确保更新
        if (getView() != null) {
            FontSizeHelper.applyFontSizeToView(getView());
        }
    }
}
